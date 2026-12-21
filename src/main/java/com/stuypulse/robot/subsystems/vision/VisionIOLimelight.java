/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.subsystems.vision;

import org.wpilib.math.geometry.Pose3d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Transform3d;

import com.limelightvision.FiducialTarget;
import com.limelightvision.Limelight;
import com.limelightvision.LimelightResults;
import com.limelightvision.PoseEstimateType;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

/** IO implementation for real Limelight hardware. */
public class VisionIOLimelight implements VisionIO {
    private final Limelight camera;

    private MegaTagMode megaTagMode;

    /**
     * Creates a new VisionIOLimelight.
     *
     * @param name The configured name of the Limelight.
     * @param robotToCamera The 3D position of the camera relative to the robot.
     */
    public VisionIOLimelight(String name, Transform3d robotToCamera) {
        this.camera = new Limelight(name);

        megaTagMode = MegaTagMode.MEGATAG_1;

        camera.setCameraPoseRobotSpaceOverride(
                new Pose3d(robotToCamera.getTranslation(), robotToCamera.getRotation()));
    }

    @Override
    public void updateInputs(VisionIOInputs inputs) {
        inputs.connected = camera.isConnected();

        // Read new pose observations from NetworkTables
        Set<Integer> tagIds = new HashSet<>();
        List<PoseObservation> poseObservations = new LinkedList<>();

        for (LimelightResults rawSample : camera.readResultsQueue()) {
            if (!rawSample.valid) { // ignore invalid results obv
                continue;
            }
            for (FiducialTarget tag : rawSample.fiducialTargets) {
                tagIds.add(tag.fiducialId);
            }
            double ambiguity = 0.0;
            // Ambiguity, using only the first tag because ambiguity isn't applicable for multitag
            if (megaTagMode == MegaTagMode.MEGATAG_1 && rawSample.fiducialTargets.length == 1) {
                ambiguity = rawSample.fiducialTargets[0].ambiguity;
            }
            poseObservations.add(
                    new PoseObservation(
                            // Timestamp, based on server timestamp of publish and latency
                            rawSample.ntTimestampMicros * 1.0e-6
                                    - rawSample.timestampMillis * 1.0e-3,

                            // 3D pose estimate
                            megaTagMode == MegaTagMode.MEGATAG_1
                                    ? rawSample.getRobotPose(PoseEstimateType.MT1_CENTERED)
                                    : rawSample.getRobotPose(PoseEstimateType.MT1_CENTERED),
                            ambiguity,

                            // Tag count
                            rawSample.fiducialTargets.length,

                            // Average tag distance
                            rawSample.avgTagDistanceMeters,

                            // Observation type
                            megaTagMode == MegaTagMode.MEGATAG_1
                                    ? PoseObservationType.MEGATAG_1
                                    : PoseObservationType.MEGATAG_2));

            // queue is oldest first, so these end up holding the newest stuff

            // Update target observation
            inputs.latestTargetObservation =
                    new TargetObservation(
                            Rotation2d.fromDegrees(rawSample.txDegrees),
                            Rotation2d.fromDegrees(rawSample.tyDegrees));

            inputs.currentPipeline =
                    (int) rawSample.pipelineIndex; // why is it stored as a double what
        }

        // Save pose observations to inputs object
        inputs.poseObservations = new PoseObservation[poseObservations.size()];
        for (int i = 0; i < poseObservations.size(); i++) {
            inputs.poseObservations[i] = poseObservations.get(i);
        }

        // Save tag IDs to inputs objects
        inputs.tagIds = new int[tagIds.size()];
        int i = 0;
        for (int id : tagIds) {
            inputs.tagIds[i++] = id;
        }
    }

    @Override
    public void applyOutputs(VisionIOOutputs outputs) {
        camera.setPipelineIndex(outputs.pipeline);

        this.megaTagMode = outputs.megaTagMode;

        camera.setFiducialIdFiltersOverride(outputs.aprilTagWhitelist);
        camera.setIMUMode(outputs.imuMode);
    }
}
