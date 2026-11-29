/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.subsystems.vision;

import com.stuypulse.robot.subsystems.vision.VisionConstants.CameraType;

import org.wpilib.math.geometry.Pose3d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Transform3d;

import com.limelightvision.DetectorTarget;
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

        camera.setCameraPose_RobotSpaceOverride(
                new Pose3d(robotToCamera.getTranslation(), robotToCamera.getRotation()), false);
    }

    @Override
    public void updateInputs(VisionIOInputs inputs) {
        inputs.connected = camera.isConnected();

        inputs.currentPipeline = camera.getCurrentPipelineIndex();

        // Update target observation
        inputs.latestTargetObservation =
                new TargetObservation(
                        Rotation2d.fromDegrees(camera.getTXDegrees()),
                        Rotation2d.fromDegrees(camera.getTYDegrees()));

        // Read new pose observations from NetworkTables
        Set<Integer> tagIds = new HashSet<>();
        List<PoseObservation> poseObservations = new LinkedList<>();
        List<ObjectObservation> objectDetections = new LinkedList<>();

        for (LimelightResults rawSample : camera.readResultsQueue()) {
            if (!rawSample.valid) { // ignore invalid results obv
                continue;
            }

            if (rawSample.detectorTargets.length > 0) {
                for (DetectorTarget detection : rawSample.detectorTargets) {
                    objectDetections.add(
                            new ObjectObservation(
                                    getTimestamp(rawSample),
                                    detection.confidence,
                                    Rotation2d.fromDegrees(detection.txDegreesNoCrosshair),
                                    Rotation2d.fromDegrees(detection.tyDegreesNoCrosshair),
                                    detection.targetAreaPercent,
                                    detection.classId,
                                    CameraType.LIMELIGHT));
                }
            } else {
                for (FiducialTarget tag : rawSample.fiducialTargets) {
                    tagIds.add(tag.fiducialId);
                }
                double ambiguity = 0.0;
                // Ambiguity, using only the first tag because ambiguity isn't applicable for
                // multitag
                if (megaTagMode == MegaTagMode.MEGATAG_1 && rawSample.fiducialTargets.length == 1) {
                    ambiguity = rawSample.fiducialTargets[0].ambiguity;
                }
                poseObservations.add(
                        new PoseObservation(
                                getTimestamp(rawSample),

                                // 3D pose estimate
                                get3dPoseEstimate(rawSample),
                                ambiguity,

                                // Tag count
                                rawSample.fiducialTargets.length,

                                // Average tag distance
                                rawSample.avgTagDistanceMeters,

                                // Observation type
                                getObservationType()));
            }
        }

        // Save pose observations to inputs object
        inputs.poseObservations = new PoseObservation[poseObservations.size()];
        for (int i = 0; i < poseObservations.size(); i++) {
            inputs.poseObservations[i] = poseObservations.get(i);
        }

        inputs.objectDetections = new ObjectObservation[objectDetections.size()];
        for (int i = 0; i < objectDetections.size(); i++) {
            inputs.objectDetections[i] = objectDetections.get(i);
        }

        // Save tag IDs to inputs objects
        inputs.tagIds = new int[tagIds.size()];
        int i = 0;
        for (int id : tagIds) {
            inputs.tagIds[i++] = id;
        }
    }

    private PoseObservationType getObservationType() {
        return megaTagMode == MegaTagMode.MEGATAG_1
                ? PoseObservationType.MEGATAG_1
                : PoseObservationType.MEGATAG_2;
    }

    private Pose3d get3dPoseEstimate(LimelightResults sample) {
        return megaTagMode == MegaTagMode.MEGATAG_1
                ? sample.getRobotPose(PoseEstimateType.MT1_WPIBLUE)
                : sample.getRobotPose(PoseEstimateType.MT2_WPIBLUE);
    }

    /**
     * Timestamp, based on server timestamp of publish and latency
     *
     * @param sample Limelight result to get the timestamp of
     * @return The timestamp of the Limelight result
     */
    private double getTimestamp(LimelightResults sample) {
        return sample.ntTimestampMicros * 1.0e-6 - sample.timestampMillis * 1.0e-3;
    }

    @Override
    public void applyOutputs(VisionIOOutputs outputs) {
        camera.setPipelineIndex(outputs.pipeline);

        this.megaTagMode = outputs.megaTagMode;

        camera.setFiducialIDFiltersOverride(outputs.aprilTagWhitelist);
        camera.setIMUMode(outputs.imuMode);
    }
}
