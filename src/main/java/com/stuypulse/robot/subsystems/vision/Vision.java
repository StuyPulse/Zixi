/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.subsystems.vision;

import com.stuypulse.robot.constants.FieldConstants;
import com.stuypulse.robot.constants.GlobalSettings;
import com.stuypulse.robot.subsystems.vision.VisionConstants.Camera;
import com.stuypulse.robot.subsystems.vision.VisionConstants.Pipeline;
import com.stuypulse.robot.subsystems.vision.VisionConstants.VisionSettings;
import com.stuypulse.robot.subsystems.vision.VisionIO.MegaTagMode;
import com.stuypulse.robot.subsystems.vision.VisionIO.PoseObservation;
import com.stuypulse.robot.subsystems.vision.VisionIO.PoseObservationType;
import com.stuypulse.robot.subsystems.vision.VisionIO.VisionIOOutputs;
import com.stuypulse.robot.util.PeriodicSubsystem;

import org.wpilib.command3.Command;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Pose3d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.linalg.Matrix;
import org.wpilib.math.linalg.VecBuilder;
import org.wpilib.math.numbers.N1;
import org.wpilib.math.numbers.N3;
import org.wpilib.system.Timer;
import org.wpilib.util.Alert;
import org.wpilib.util.option.Option;
import org.wpilib.util.option.Some;

import com.limelightvision.IMUMode;
import com.limelightvision.Limelight;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.function.Supplier;
import org.littletonrobotics.junction.Logger;

public class Vision extends PeriodicSubsystem {
    private static final Alert pipelineDesync =
            new Alert(
                    "VisionPipelineDesync",
                    "Not every camera instance has the same pipeline input value.",
                    Alert.Level.LOW);

    /**
     * CameraEntry enforces coexistence of each camera's IO object, inputs, outputs, and alert.
     *
     * @param io IO handler for the camera
     * @param inputs Inputs buffer for the camera
     * @param outputs Outputs buffer for the camera
     * @param disconnectedAlerts Alert instance for the camera being disconnected
     */
    private static record CameraEntry(
            VisionIO io,
            VisionIOInputsAutoLogged inputs,
            VisionIOOutputs outputs,
            Alert disconnectedAlerts) {
        public CameraEntry(VisionIO io, String name) {
            this(
                    io,
                    new VisionIOInputsAutoLogged(),
                    new VisionIOOutputs(),
                    new Alert(
                            "Camera" + name + "Disconnect",
                            "Vision camera " + name + " is disconnected.",
                            Alert.Level.MEDIUM));
        }
    }

    private final VisionConsumer consumer;
    private final EnumMap<Camera, CameraEntry> cameras;
    private final Supplier<Rotation2d> rotationSupplier;

    private final Timer hdrTimer;

    public Vision(
            VisionConsumer consumer,
            EnumMap<Camera, VisionIO> cameraIOMap,
            Supplier<Rotation2d> rotationSupplier) {
        this.consumer = consumer;

        this.rotationSupplier = rotationSupplier;

        this.hdrTimer = new Timer();

        this.cameras = new EnumMap<>(Camera.class);
        // fill out the cameras with blank inputs & outputs
        cameraIOMap.forEach(
                (camera, io) -> cameras.put(camera, new CameraEntry(io, camera.getName())));

        hdrTimer.start();
    }

    /**
     * Returns the X angle to the best target, which can be used for simple servoing with vision.
     *
     * @param camera The camera to use
     */
    public Rotation2d getTargetX(Camera camera) {
        return cameras.get(camera).inputs().latestTargetObservation.tx();
    }

    /**
     * Returns the pipeline, which may or may not be present.
     *
     * @return Pipeline index as an {@link #Option}.
     */
    public Option<Integer> getPipeline() {
        Iterator<CameraEntry> iterator = cameras.values().iterator();
        if (!iterator.hasNext()) { // if there are no cameras, there are no pipelines
            return Option.none();
        }
        // find the first pipeline
        int first = iterator.next().inputs().currentPipeline;
        // check against first pipeline
        boolean pipelinesAllSame =
                cameras.values().stream().allMatch(i -> i.inputs().currentPipeline == first);
        pipelineDesync.set(
                !pipelinesAllSame); // set the alert to the opposite of whether all the pipelines
        // are the same
        // return the first pipeline regardless if all pipelines are the same, not too strict about
        // it
        return Option.some(first);
    }

    @Override
    public void periodic() {
        for (Entry<Camera, CameraEntry> entry : cameras.entrySet()) {
            VisionIO currentIO = entry.getValue().io();
            VisionIOInputsAutoLogged currentInputs = entry.getValue().inputs();
            currentIO.updateInputs(currentInputs);
            Logger.processInputs("Vision/" + entry.getKey().getName(), currentInputs);
        }
        Limelight.setSharedRobotOrientation(rotationSupplier.get().getDegrees());

        // inputs should update regardless of being enabled
        if (!GlobalSettings.EnabledSubsystems.VISION.get()) {
            return;
        }

        Option<Integer> pipelineOption = getPipeline();

        if (hdrTimer.hasElapsed(VisionConstants.VisionSettings.HDR_SWITCHING_INTERVAL)
                && VisionConstants.VisionSettings.HDR_ENABLED.get()
                && pipelineOption instanceof Some(Integer pipeline)) {
            int nextPipeline =
                    pipeline == Pipeline.HIGH_SUN.getIndex()
                            ? Pipeline.LOW_SUN.getIndex()
                            : Pipeline.HIGH_SUN.getIndex();

            for (CameraEntry entry : cameras.values()) {
                entry.outputs().pipeline = nextPipeline;
            }

            hdrTimer.reset();
        }

        // Initialize logging values
        List<Pose3d> allTagPoses = new ArrayList<>();
        List<Pose3d> allRobotPoses = new ArrayList<>();
        List<Pose3d> allRobotPosesAccepted = new ArrayList<>();
        List<Pose3d> allRobotPosesRejected = new ArrayList<>();

        // Loop over cameras
        for (Entry<Camera, CameraEntry> entry : cameras.entrySet()) {
            Camera currentCamera = entry.getKey();
            VisionIOInputsAutoLogged currentInputs = entry.getValue().inputs();

            // Update disconnected alert
            entry.getValue().disconnectedAlerts().set(!currentInputs.connected);

            // Initialize logging values
            List<Pose3d> tagPoses = new ArrayList<>();
            List<Pose3d> robotPoses = new ArrayList<>();
            List<Pose3d> robotPosesAccepted = new ArrayList<>();
            List<Pose3d> robotPosesRejected = new ArrayList<>();

            // Add tag poses
            for (int tagId : currentInputs.tagIds) {
                Optional<Pose3d> tagPose = FieldConstants.FIELD_LAYOUT.getTagPose(tagId);
                if (tagPose.isPresent()) {
                    tagPoses.add(tagPose.get());
                }
            }

            // Loop over pose observations
            for (PoseObservation observation : currentInputs.poseObservations) {
                // Check whether to reject pose
                boolean rejectPose =
                        observation.tagCount() == 0 // Must have at least one tag
                                || (observation.tagCount() == 1
                                        && observation.ambiguity()
                                                > VisionSettings
                                                        .MAX_AMBIGUITY) // Cannot be high ambiguity
                                || Math.abs(observation.pose().getZ())
                                        > VisionSettings
                                                .MAX_Z_ERROR // Must have realistic Z coordinate

                                // Must be within the field boundaries
                                || observation.pose().getX() < 0.0
                                || observation.pose().getX()
                                        > FieldConstants.FIELD_LAYOUT.getFieldLength()
                                || observation.pose().getY() < 0.0
                                || observation.pose().getY()
                                        > FieldConstants.FIELD_LAYOUT.getFieldWidth();

                // Add pose to log
                robotPoses.add(observation.pose());
                if (rejectPose) {
                    robotPosesRejected.add(observation.pose());
                } else {
                    robotPosesAccepted.add(observation.pose());
                }

                // Skip if rejected
                if (rejectPose) {
                    continue;
                }

                // Calculate standard deviations
                double stdDevFactor =
                        Math.pow(observation.averageTagDistance(), 2.0) / observation.tagCount();
                double linearStdDev = VisionSettings.LINEAR_STD_DEV_BASELINE * stdDevFactor;
                double angularStdDev = VisionSettings.ANGULAR_STD_DEV_BASELINE * stdDevFactor;
                if (observation.type() == PoseObservationType.MEGATAG_2) {
                    linearStdDev *= VisionSettings.LINEAR_STD_DEV_MEGATAG_2_FACTOR;
                    angularStdDev *= VisionSettings.ANGULAR_STD_DEV_MEGATAG_2_FACTOR;
                }
                linearStdDev *= currentCamera.getStdDevFactor();
                angularStdDev *= currentCamera.getStdDevFactor();

                // Send vision observation
                consumer.accept(
                        observation.pose().toPose2d(),
                        observation.timestamp(),
                        VecBuilder.fill(linearStdDev, linearStdDev, angularStdDev));
            }

            // Log camera metadata
            Logger.recordOutput(
                    "Vision/Camera_" + currentCamera.getName() + "/TagPoses",
                    tagPoses.toArray(new Pose3d[tagPoses.size()]));
            Logger.recordOutput(
                    "Vision/Camera_" + currentCamera.getName() + "/RobotPoses",
                    robotPoses.toArray(new Pose3d[robotPoses.size()]));
            Logger.recordOutput(
                    "Vision/Camera_" + currentCamera.getName() + "/RobotPosesAccepted",
                    robotPosesAccepted.toArray(new Pose3d[robotPosesAccepted.size()]));
            Logger.recordOutput(
                    "Vision/Camera_" + currentCamera.getName() + "/RobotPosesRejected",
                    robotPosesRejected.toArray(new Pose3d[robotPosesRejected.size()]));
            allTagPoses.addAll(tagPoses);
            allRobotPoses.addAll(robotPoses);
            allRobotPosesAccepted.addAll(robotPosesAccepted);
            allRobotPosesRejected.addAll(robotPosesRejected);
        }

        // Log summary data
        Logger.recordOutput("Vision/Summary/TagPoses", allTagPoses.toArray(new Pose3d[0]));
        Logger.recordOutput("Vision/Summary/RobotPoses", allRobotPoses.toArray(new Pose3d[0]));
        Logger.recordOutput(
                "Vision/Summary/RobotPosesAccepted", allRobotPosesAccepted.toArray(new Pose3d[0]));
        Logger.recordOutput(
                "Vision/Summary/RobotPosesRejected", allRobotPosesRejected.toArray(new Pose3d[0]));
    }

    @Override
    public void periodicAfterScheduler() {
        for (CameraEntry entry : cameras.values()) {
            entry.io().applyOutputs(entry.outputs());
        }
    }

    /** Represents a class that accepts pose estimation results. */
    @FunctionalInterface
    public static interface VisionConsumer {
        /**
         * Take a timestamped pose estimate.
         *
         * @param visionRobotPose Estimated robot pose.
         * @param timestampSeconds Timestamp in seconds.
         * @param visionMeasurementStdDevs Standard deviations of the measurement.
         */
        public void accept(
                Pose2d visionRobotPose,
                double timestampSeconds,
                Matrix<N3, N1> visionMeasurementStdDevs);
    }

    /** Enables vision via the global {@link GlobalSettings.EnabledSubsystems} entry. */
    public void enable() {
        GlobalSettings.EnabledSubsystems.VISION.set(true);
    }

    /** Disables vision via the global {@link GlobalSettings.EnabledSubsystems} entry. */
    public void disable() {
        GlobalSettings.EnabledSubsystems.VISION.set(false);
    }

    /**
     * Sets the next pipeline for all cameras.
     *
     * @param pipeline Next pipeline.
     */
    public Command setPipeline(int pipeline) {
        return run(coroutine -> {
                    for (CameraEntry entry : cameras.values()) {
                        entry.outputs().pipeline = pipeline;
                    }
                })
                .named("Vision Set Pipeline");
    }

    /**
     * Sets the {@link MegaTagMode} for all cameras, wrapped as a command.
     *
     * @param mode New megatag mode.
     * @return Command that sets the megatag mode when run.
     */
    public Command setMegaTagMode(MegaTagMode mode) {
        return run(coroutine -> {
                    for (CameraEntry entry : cameras.values()) {
                        entry.outputs().megaTagMode = mode;
                    }
                })
                .named("Vision Set MegaTag Mode");
    }

    /**
     * Commands vision enabling via the global {@link GlobalSettings.EnabledSubsystems} entry.
     *
     * @return Command that enables via EnabledSubsystems.
     */
    public Command setVisionEnabled() {
        return run(coroutine -> {
                    this.enable();
                })
                .named("Vision Set Enabled");
    }

    /**
     * Commands vision disabling via the global {@link GlobalSettings.EnabledSubsystems} entry.
     *
     * @return Command that disables via EnabledSubsystems.
     */
    public Command setVisionDisabled() {
        return run(coroutine -> {
                    this.disable();
                })
                .named("Vision Set Disabled");
    }

    /**
     * Sets the AprilTag allowlist for all cameras via a command.
     *
     * @param allowlist Fiducial IDs for all allowed AprilTags.
     * @return Comamnd that sets the allowlist.
     */
    public Command setAprilTagAllowlist(int[] allowlist) {
        return run(coroutine -> {
                    for (CameraEntry entry : cameras.values()) {
                        entry.outputs().aprilTagAllowlist = allowlist.clone();
                    }
                })
                .named("Vision Set AprilTag Allowlist");
    }

    /**
     * Sets the IMU mode for all cameras via a command.
     *
     * @param allowlist Inertial measurement unit (IMU) mode.
     * @see IMUMode
     * @param name Name for the command
     * @return Comamnd that sets the IMU mode.
     */
    private Command setIMUMode(IMUMode imuMode, String name) {
        return run(coroutine -> {
                    for (CameraEntry entry : cameras.values()) {
                        entry.outputs().imuMode = imuMode;
                    }
                })
                .named(name);
    }

    /**
     * Sets the IMU mode for all cameras via a command.
     *
     * @param allowlist Inertial measurement unit (IMU) mode.
     * @see IMUMode
     * @return Comamnd that sets the IMU mode.
     */
    public Command setIMUMode(IMUMode imuMode) {
        return setIMUMode(imuMode, "Vision Set IMU Mode");
    }

    /**
     * Resets the IMU mode to the default for all cameras via a command.
     *
     * @see VisionSettings
     * @return Comamnd that resets the IMU mode.
     */
    public Command resetIMU() {
        return setIMUMode(VisionSettings.RESET_IMU_MODE, "Vision Reset IMU");
    }
}
