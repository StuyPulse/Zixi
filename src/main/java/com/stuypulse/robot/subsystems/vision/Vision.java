/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.subsystems.vision;

import static org.wpilib.units.Units.Meters;

import com.stuypulse.robot.constants.FieldConstants;
import com.stuypulse.robot.constants.GlobalSettings;
import com.stuypulse.robot.subsystems.vision.VisionConstants.Camera;
import com.stuypulse.robot.subsystems.vision.VisionConstants.Pipeline;
import com.stuypulse.robot.subsystems.vision.VisionConstants.VisionSettings;
import com.stuypulse.robot.subsystems.vision.VisionIO.MegaTagMode;
import com.stuypulse.robot.subsystems.vision.VisionIO.ObjectObservation;
import com.stuypulse.robot.subsystems.vision.VisionIO.PoseObservation;
import com.stuypulse.robot.subsystems.vision.VisionIO.PoseObservationType;
import com.stuypulse.robot.subsystems.vision.VisionIO.VisionIOOutputs;
import com.stuypulse.robot.util.PeriodicSubsystem;

import org.wpilib.command3.Command;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Pose3d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Rotation3d;
import org.wpilib.math.geometry.Transform2d;
import org.wpilib.math.geometry.Transform3d;
import org.wpilib.math.geometry.Translation2d;
import org.wpilib.math.linalg.Matrix;
import org.wpilib.math.linalg.VecBuilder;
import org.wpilib.math.numbers.N1;
import org.wpilib.math.numbers.N3;
import org.wpilib.system.Timer;
import org.wpilib.util.Alert;

import com.limelightvision.IMUMode;
import com.limelightvision.Limelight;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.littletonrobotics.junction.Logger;
import org.photonvision.PhotonUtils;

public class Vision extends PeriodicSubsystem {
    private final VisionConsumer consumer;
    private final EnumMap<Camera, VisionIO> io;
    private final Supplier<Pose2d> poseSupplier;
    private final EnumMap<Camera, VisionIOInputsAutoLogged> inputs;
    private final EnumMap<Camera, VisionIOOutputs> outputs;
    private final EnumMap<Camera, Alert> disconnectedAlerts;

    private final Timer hdrTimer;

    public Vision(
            VisionConsumer consumer,
            EnumMap<Camera, VisionIO> cameraIOMap,
            Supplier<Pose2d> poseSupplier) {
        this.consumer = consumer;

        this.io = new EnumMap<>(cameraIOMap);

        this.poseSupplier = poseSupplier;

        // Initialize inputs
        this.inputs = new EnumMap<>(Camera.class);
        this.outputs = new EnumMap<>(Camera.class);

        // Initialize disconnected alerts
        this.disconnectedAlerts = new EnumMap<>(Camera.class);

        this.hdrTimer = new Timer();
        for (Camera camera : io.keySet()) {
            inputs.put(camera, new VisionIOInputsAutoLogged());
            outputs.put(camera, new VisionIOOutputs());
            disconnectedAlerts.put(
                    camera,
                    new Alert(
                            "Camera" + camera.getName() + "Disconnect",
                            "Vision camera " + camera.getName() + " is disconnected.",
                            Alert.Level.MEDIUM));
        }

        hdrTimer.start();
    }

    /**
     * Returns the X angle to the best target, which can be used for simple servoing with vision.
     *
     * @param camera The camera to use
     */
    public Rotation2d getTargetX(Camera camera) {
        return inputs.get(camera).latestTargetObservation.tx();
    }

    public Optional<Integer> getPipeline() {
        Iterator<VisionIOInputsAutoLogged> iterator = inputs.values().iterator();
        return iterator.hasNext() ? Optional.of(iterator.next().currentPipeline) : Optional.empty();
    }

    /**
     * Creates an object detection filter with custom thresholds.
     *
     * @param minConfidence minimum detection confidence (0.0 to 1.0)
     * @param minAreaPercent minimum target area percentage (0.0 to 100.0)
     * @param classId class id of object
     * @return a configured {@link Predicate} for {@link ObjectObservation}
     */
    public static Predicate<ObjectObservation> createObjectFilter(
            double minConfidence, double minAreaPercent, int classId) {
        return obs ->
                obs.confidence() >= minConfidence
                        && obs.area() >= minAreaPercent
                        && obs.classId() == classId;
    }

    /**
     * Default filter for object detection getters. This filters based on the minimum confidence,
     * minimum area, and target class id settings provided in {@link VisionSettings}.
     *
     * <p>This filter can be extended by using {@link Predicate#and(Predicate)} or {@link
     * Predicate#or(Predicate)}.
     *
     * <p>Example
     *
     * <pre>{@code
     * vision.getFilteredObjectPoses(
     *     Vision.DEFAULT_OBJECT_FILTER.and(obj -> obj.confidence() > 0.8)
     * )
     * }</pre>
     *
     * If you extend this, you cannot "loosen" a predicate; you can only make it stricter. To make
     * one predicate looser while keeping the rest the same, see {@link #createObjectFilter(double,
     * double, int)}.
     *
     * @see #createObjectFilter(double, double, int)
     */
    public static final Predicate<ObjectObservation> DEFAULT_OBJECT_FILTER =
            obs ->
                    obs.confidence() >= VisionSettings.MIN_CONFIDENCE
                            && obs.area() >= VisionSettings.MIN_AREA_PERCENT
                            && obs.classId() == VisionSettings.TARGET_CLASS_ID;

    /**
     * Returns whether at least one camera sees a valid object matching {@link
     * #DEFAULT_OBJECT_FILTER}.
     *
     * @return true if at least one valid object pose is detected; false otherwise.
     */
    public boolean hasObject() {
        return !getObjectPoses().isEmpty();
    }

    /**
     * Returns whether at least one camera sees a valid object matching a custom filter.
     *
     * @param filter custom filter predicate to filter raw {@link ObjectObservation} detections
     * @return true if at least one matching object pose is detected; false otherwise.
     */
    public boolean hasObject(Predicate<ObjectObservation> filter) {
        return !getFilteredObjectPoses(filter).isEmpty();
    }

    /**
     * Computes field-relative 3D poses for all detected objects across all cameras that satisfy the
     * given filter.
     *
     * @param filter custom filter predicate to filter raw {@link ObjectObservation} detections
     * @return a list of field-relative {@link Pose3d} estimates for all matching objects
     */
    public List<Pose3d> getFilteredObjectPoses(Predicate<ObjectObservation> filter) {
        List<Pose3d> poses = new ArrayList<>();
        for (Entry<Camera, VisionIO> entry : io.entrySet()) {
            VisionIOInputsAutoLogged currentInputs = inputs.get(entry.getKey());
            for (ObjectObservation observation : currentInputs.objectDetections) {
                if (!filter.test(observation)) continue;

                getObjectFieldPose(
                                poseSupplier.get(),
                                entry.getKey().getRobotToCamera(),
                                observation.yaw().getRadians(),
                                observation.pitch().getRadians(),
                                VisionSettings.TARGET_CENTER_HEIGHT.in(Meters))
                        .ifPresent(poses::add);
            }
        }

        return poses;
    }

    /**
     * Computes field-relative 3D poses for all detected objects across all cameras that satisfy
     * {@link #DEFAULT_OBJECT_FILTER}.
     *
     * @return a list of field-relative {@link Pose3d} estimates for all matching objects
     */
    public List<Pose3d> getObjectPoses() {
        return getFilteredObjectPoses(DEFAULT_OBJECT_FILTER);
    }

    /**
     * Finds the closest object to the robot's 2D pose that satisfies the given filter.
     *
     * @param filter custom filter predicate to filter raw {@link ObjectObservation} detections
     * @return the nearest object's {@link Pose3d} or {@link Optional#empty()} if no matching
     *     objects are found.
     */
    public Optional<Pose3d> getClosestObjectPose(Predicate<ObjectObservation> filter) {
        Translation2d robotTranslation = poseSupplier.get().getTranslation();
        return getFilteredObjectPoses(filter).stream()
                .min(
                        Comparator.comparingDouble(
                                pose ->
                                        pose.toPose2d()
                                                .getTranslation()
                                                .getDistance(robotTranslation)));
    }

    /**
     * Finds the closest detected object to the robot's 2D pose that satisfies {@link
     * #DEFAULT_OBJECT_FILTER}.
     *
     * @return the nearest object's {@link Pose3d} or {@link Optional#empty()} if no matching
     *     objects are found.
     */
    public Optional<Pose3d> getClosestObjectPose() {
        return getClosestObjectPose(DEFAULT_OBJECT_FILTER);
    }

    @Override
    public void periodic() {
        for (Entry<Camera, VisionIO> entry : io.entrySet()) {
            VisionIO currentIO = entry.getValue();
            VisionIOInputsAutoLogged currentInputs = inputs.get(entry.getKey());
            currentIO.updateInputs(currentInputs);
            Logger.processInputs("Vision/" + entry.getKey().getName(), currentInputs);
        }
        Limelight.setSharedRobotOrientation(poseSupplier.get().getRotation().getDegrees());

        // inputs should update regardless of being enabled
        if (!GlobalSettings.EnabledSubsystems.VISION.get()) {
            return;
        }

        Optional<Integer> pipeline = getPipeline();

        if (hdrTimer.hasElapsed(VisionConstants.VisionSettings.HDR_SWITCHING_INTERVAL)
                && VisionConstants.VisionSettings.HDR_ENABLED.get()
                && pipeline.isPresent()) {
            int nextPipeline =
                    pipeline.get() == Pipeline.HIGH_SUN.getIndex()
                            ? Pipeline.LOW_SUN.getIndex()
                            : Pipeline.HIGH_SUN.getIndex();

            for (VisionIOOutputs outputs : outputs.values()) {
                outputs.pipeline = nextPipeline;
            }

            hdrTimer.reset();
        }

        // Initialize logging values
        List<Pose3d> allTagPoses = new LinkedList<>();
        List<Pose3d> allRobotPoses = new LinkedList<>();
        List<Pose3d> allRobotPosesAccepted = new LinkedList<>();
        List<Pose3d> allRobotPosesRejected = new LinkedList<>();
        List<ObjectObservation> allObjectDetectionsAccepted = new LinkedList<>();
        List<ObjectObservation> allObjectDetectionsRejected = new LinkedList<>();
        List<Pose3d> allObjectPoses = new LinkedList<>();

        // Loop over cameras
        for (Entry<Camera, VisionIO> entry : io.entrySet()) {
            Camera currentCamera = entry.getKey();
            VisionIOInputsAutoLogged currentInputs = inputs.get(currentCamera);

            // Update disconnected alert
            disconnectedAlerts.get(currentCamera).set(!currentInputs.connected);

            // Initialize logging values
            List<Pose3d> tagPoses = new LinkedList<>();
            List<Pose3d> robotPoses = new LinkedList<>();
            List<Pose3d> robotPosesAccepted = new LinkedList<>();
            List<Pose3d> robotPosesRejected = new LinkedList<>();
            List<ObjectObservation> objectDetectionsAccepted = new LinkedList<>();
            List<ObjectObservation> objectDetectionsRejected = new LinkedList<>();
            List<Pose3d> objectPoses = new LinkedList<>();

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

            // Loop over object detections
            for (ObjectObservation observation : currentInputs.objectDetections) {
                boolean reject =
                        observation.confidence() < VisionSettings.MIN_CONFIDENCE
                                || observation.classId() != VisionSettings.TARGET_CLASS_ID
                                || observation.area() < VisionSettings.MIN_AREA_PERCENT;

                if (reject) {
                    objectDetectionsRejected.add(observation);
                    continue;
                }

                Optional<Pose3d> objectPose =
                        getObjectFieldPose(
                                poseSupplier.get(),
                                currentCamera.getRobotToCamera(),
                                observation.yaw().getRadians(),
                                observation.pitch().getRadians(),
                                VisionSettings.TARGET_CENTER_HEIGHT.in(Meters));

                if (objectPose.isPresent()) {
                    objectDetectionsAccepted.add(observation);
                    objectPoses.add(objectPose.get());
                } else {
                    objectDetectionsRejected.add(observation);
                }
            }

            // Log camera metadata
            String cameraTable = "Vision/Camera_" + currentCamera.getName();
            Logger.recordOutput(
                    cameraTable + "/TagPoses", tagPoses.toArray(new Pose3d[tagPoses.size()]));
            Logger.recordOutput(
                    cameraTable + "/RobotPoses", robotPoses.toArray(new Pose3d[robotPoses.size()]));
            Logger.recordOutput(
                    cameraTable + "/RobotPosesAccepted",
                    robotPosesAccepted.toArray(new Pose3d[robotPosesAccepted.size()]));
            Logger.recordOutput(
                    cameraTable + "/RobotPosesRejected",
                    robotPosesRejected.toArray(new Pose3d[robotPosesRejected.size()]));

            Logger.recordOutput(
                    cameraTable + "/ObjectPoses",
                    objectPoses.toArray(new Pose3d[objectPoses.size()]));
            Logger.recordOutput(
                    cameraTable + "/ObjectDetectionsAccepted",
                    objectDetectionsAccepted.toArray(new ObjectObservation[0]));
            Logger.recordOutput(
                    cameraTable + "/ObjectDetectionsRejected",
                    objectDetectionsRejected.toArray(new ObjectObservation[0]));

            allTagPoses.addAll(tagPoses);
            allRobotPoses.addAll(robotPoses);
            allRobotPosesAccepted.addAll(robotPosesAccepted);
            allRobotPosesRejected.addAll(robotPosesRejected);
            allObjectDetectionsAccepted.addAll(objectDetectionsAccepted);
            allObjectDetectionsRejected.addAll(objectDetectionsRejected);
            allObjectPoses.addAll(objectPoses);
        }

        // Log summary data
        String summaryTable = "Vision/Summary";
        Logger.recordOutput(summaryTable + "/TagPoses", allTagPoses.toArray(new Pose3d[0]));
        Logger.recordOutput(summaryTable + "/RobotPoses", allRobotPoses.toArray(new Pose3d[0]));
        Logger.recordOutput(
                summaryTable + "/RobotPosesAccepted", allRobotPosesAccepted.toArray(new Pose3d[0]));
        Logger.recordOutput(
                summaryTable + "/RobotPosesRejected", allRobotPosesRejected.toArray(new Pose3d[0]));

        String objDetSummaryTable = summaryTable + "/ObjectDetection";
        Logger.recordOutput(objDetSummaryTable + "/HasObject", !allObjectPoses.isEmpty());
        Logger.recordOutput(
                objDetSummaryTable + "/Total",
                allObjectDetectionsAccepted.size() + allObjectDetectionsRejected.size());
        Logger.recordOutput(
                objDetSummaryTable + "/Accepted",
                allObjectDetectionsAccepted.toArray(new ObjectObservation[0]));
        Logger.recordOutput(
                objDetSummaryTable + "/Rejected",
                allObjectDetectionsRejected.toArray(new ObjectObservation[0]));
    }

    @Override
    public void periodicAfterScheduler() {
        for (Entry<Camera, VisionIO> entry : io.entrySet()) {
            entry.getValue().applyOutputs(outputs.get(entry.getKey()));
        }
    }

    @FunctionalInterface
    public static interface VisionConsumer {
        public void accept(
                Pose2d visionRobotPoseMeters,
                double timestampSeconds,
                Matrix<N3, N1> visionMeasurementStdDevs);
    }

    public void enable() {
        GlobalSettings.EnabledSubsystems.VISION.set(true);
    }

    public void disable() {
        GlobalSettings.EnabledSubsystems.VISION.set(false);
    }

    /**
     * From
     * https://github.com/StuyPulse/Tribecbot/blob/fuel-det/src/main/java/com/stuypulse/robot/subsystems/vision/LimelightVision.java#L236
     * getFuelFieldPose()
     */
    private Optional<Pose3d> getObjectFieldPose(
            Pose2d robotPose,
            Transform3d robotToCamera,
            double yawRad,
            double pitchRad,
            double targetCenterHeightMeters) {
        double cameraPitchRad = -robotToCamera.getRotation().getY();
        double distance =
                PhotonUtils.calculateDistanceToTargetMeters(
                        robotToCamera.getZ(), targetCenterHeightMeters, cameraPitchRad, pitchRad);

        if (distance <= 0 || Double.isNaN(distance)) {
            return Optional.empty();
        }

        Translation2d cameraToObjHorizontal =
                PhotonUtils.estimateCameraToTargetTranslation(distance, new Rotation2d(-yawRad));
        Transform2d robotToCamera2d =
                new Transform2d(
                        robotToCamera.getTranslation().toTranslation2d(),
                        robotToCamera.getRotation().toRotation2d());

        Pose2d fieldToObj2d =
                robotPose
                        .transformBy(robotToCamera2d)
                        .transformBy(new Transform2d(cameraToObjHorizontal, new Rotation2d()));

        Pose3d fieldToObj3d =
                new Pose3d(
                        fieldToObj2d.getX(),
                        fieldToObj2d.getY(),
                        targetCenterHeightMeters,
                        new Rotation3d());
        return Optional.of(fieldToObj3d);
    }

    public Command setPipeline(int pipeline) {
        return run(coroutine -> {
                    for (VisionIOOutputs output : outputs.values()) {
                        output.pipeline = pipeline;
                    }
                })
                .named("Vision Set Pipeline");
    }

    public Command setMegaTagMode(MegaTagMode mode) {
        return run(coroutine -> {
                    for (VisionIOOutputs output : outputs.values()) {
                        output.megaTagMode = mode;
                    }
                })
                .named("Vision Set MegaTag Mode");
    }

    public Command setVisionEnabled() {
        return run(coroutine -> {
                    this.enable();
                })
                .named("Vision Set Enabled");
    }

    public Command setVisionDisabled() {
        return run(coroutine -> {
                    this.disable();
                })
                .named("Vision Set Enabled");
    }

    public Command setAprilTagWhitelist(int[] whitelist) {
        return run(coroutine -> {
                    for (VisionIOOutputs output : outputs.values()) {
                        output.aprilTagWhitelist = whitelist.clone();
                    }
                })
                .named("Vision Set April Tag Whitelist");
    }

    private Command setIMUMode(IMUMode imuMode, String name) {
        return run(coroutine -> {
                    for (VisionIOOutputs output : outputs.values()) {
                        output.imuMode = imuMode;
                    }
                })
                .named(name);
    }

    public Command setIMUMode(IMUMode imuMode) {
        return setIMUMode(imuMode, "Vision Set IMU Mode");
    }

    public Command resetIMU() {
        return setIMUMode(VisionSettings.RESET_IMU_MODE, "Vision Reset IMU");
    }
}
