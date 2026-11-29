/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.subsystems.vision;

import com.stuypulse.robot.constants.FieldConstants;
import com.stuypulse.robot.subsystems.vision.VisionConstants.CameraType;

import org.wpilib.math.geometry.Pose3d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Transform3d;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.photonvision.PhotonCamera;
import org.photonvision.targeting.MultiTargetPNPResult;
import org.photonvision.targeting.PhotonPipelineResult;
import org.photonvision.targeting.PhotonTrackedTarget;

/** IO implementation for real PhotonVision hardware. */
public class VisionIOPhoton implements VisionIO {
    protected final PhotonCamera camera;
    protected final Transform3d robotToCamera;

    /**
     * Creates a new VisionIOPhotonVision.
     *
     * @param name The configured name of the camera.
     * @param robotToCamera The 3D position of the camera relative to the robot.
     */
    public VisionIOPhoton(String name, Transform3d robotToCamera) {
        camera = new PhotonCamera(name);
        this.robotToCamera = robotToCamera;
    }

    @Override
    public void updateInputs(VisionIOInputs inputs) {
        inputs.connected = camera.isConnected();

        // Read new camera observations
        Set<Short> tagIds = new HashSet<>();
        List<PoseObservation> poseObservations = new LinkedList<>();
        List<ObjectObservation> objectObservations = new LinkedList<>();
        for (PhotonPipelineResult result : camera.getAllUnreadResults()) {
            // Update latest target observation
            if (result.hasTargets()) {
                inputs.latestTargetObservation =
                        new TargetObservation(
                                Rotation2d.fromDegrees(result.getBestTarget().getYaw()),
                                Rotation2d.fromDegrees(result.getBestTarget().getPitch()));
            } else {
                inputs.latestTargetObservation =
                        new TargetObservation(new Rotation2d(), new Rotation2d());
            }

            // Add pose observation
            if (result.multitagResult.isPresent()) { // Multitag result
                MultiTargetPNPResult multitagResult = result.multitagResult.get();

                // Calculate robot pose
                Transform3d fieldToCamera = multitagResult.estimatedPose.best;
                Transform3d fieldToRobot = fieldToCamera.plus(robotToCamera.inverse());
                Pose3d robotPose =
                        new Pose3d(fieldToRobot.getTranslation(), fieldToRobot.getRotation());

                // Calculate average tag distance
                double totalTagDistance = 0.0;
                for (PhotonTrackedTarget target : result.targets) {
                    totalTagDistance += target.bestCameraToTarget.getTranslation().getNorm();
                }

                // Add tag IDs
                tagIds.addAll(multitagResult.fiducialIDsUsed);

                // Add observation
                poseObservations.add(
                        new PoseObservation(
                                result.getTimestampSeconds(), // Timestamp
                                robotPose, // 3D pose estimate
                                multitagResult.estimatedPose.ambiguity, // Ambiguity
                                multitagResult.fiducialIDsUsed.size(), // Tag count
                                totalTagDistance / result.targets.size(), // Average tag distance
                                PoseObservationType.PHOTONVISION)); // Observation type

            } else if (!result.targets.isEmpty()) { // Single tag result OR object detection targets
                for (PhotonTrackedTarget target : result.targets) {
                    if (target.getFiducialId()
                            != -1) { // This means that its an AprilTag, so this is pose estimation
                        // Calculate robot pose
                        Optional<Pose3d> tagPose =
                                FieldConstants.FIELD_LAYOUT.getTagPose(target.fiducialId);
                        if (tagPose.isPresent()) {
                            Transform3d fieldToTarget =
                                    new Transform3d(
                                            tagPose.get().getTranslation(),
                                            tagPose.get().getRotation());
                            Transform3d cameraToTarget = target.bestCameraToTarget;
                            Transform3d fieldToCamera =
                                    fieldToTarget.plus(cameraToTarget.inverse());
                            Transform3d fieldToRobot = fieldToCamera.plus(robotToCamera.inverse());
                            Pose3d robotPose =
                                    new Pose3d(
                                            fieldToRobot.getTranslation(),
                                            fieldToRobot.getRotation());

                            // Add tag ID
                            tagIds.add((short) target.fiducialId);

                            // Add observation
                            poseObservations.add(
                                    new PoseObservation(
                                            result.getTimestampSeconds(), // Timestamp
                                            robotPose, // 3D pose estimate
                                            target.poseAmbiguity, // Ambiguity
                                            1, // Tag count
                                            cameraToTarget
                                                    .getTranslation()
                                                    .getNorm(), // Average tag distance
                                            PoseObservationType.PHOTONVISION)); // Observation type
                        }
                    } else if (target.getDetectedObjectClassID()
                            != 1) { // This means that there is an object detection target
                        objectObservations.add(
                                new ObjectObservation(
                                        result.getTimestampSeconds(),
                                        target.getDetectedObjectConfidence(),
                                        Rotation2d.fromDegrees(target.getYaw()),
                                        Rotation2d.fromDegrees(target.getPitch()),
                                        target.getArea(),
                                        target.getDetectedObjectClassID(),
                                        CameraType.PHOTONVISION));
                    }
                }
            }
        }

        // Save pose observations to inputs object
        inputs.poseObservations = new PoseObservation[poseObservations.size()];
        for (int i = 0; i < poseObservations.size(); i++) {
            inputs.poseObservations[i] = poseObservations.get(i);
        }

        inputs.objectDetections = new ObjectObservation[objectObservations.size()];
        for (int i = 0; i < objectObservations.size(); i++) {
            inputs.objectDetections[i] = objectObservations.get(i);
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
    }
}
