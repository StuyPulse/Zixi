/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.subsystems.vision;

import static org.wpilib.units.Units.Seconds;

import org.wpilib.math.geometry.Rotation3d;
import org.wpilib.math.geometry.Transform3d;
import org.wpilib.tunable.TunableBoolean;
import org.wpilib.tunable.Tunables;
import org.wpilib.units.measure.Time;

import com.limelightvision.IMUMode;
import java.util.Optional;

public interface VisionConstants {
    public interface VisionSettings {
        /**
         * Boolean field that is toggleable via NetworkTables that determines, globally, whether HDR
         * pipeline switching is utilized. If false, this will not run at all, overriding each
         * camera's individual hdrEnabled value.
         *
         * <p>HDR allows cameras to function effectively in a greater range of lighting by switching
         * rapidly between a variety of low, medium, and high lighting pipelines.
         */
        TunableBoolean HDR_ENABLED = Tunables.addBoolean("Vision/HDR Enabled", false);

        Time HDR_SWITCHING_INTERVAL = Seconds.of(0.5);

        IMUMode RESET_IMU_MODE = IMUMode.EXTERNAL_SEED_INTERNAL;

        // Basic filtering thresholds
        double MAX_AMBIGUITY = 0.3;
        double MAX_Z_ERROR = 0.75;

        // Standard deviation baselines, for 1 meter distance and 1 tag
        // (Adjusted automatically based on distance and # of tags)
        double LINEAR_STD_DEV_BASELINE = 0.02; // Meters
        double ANGULAR_STD_DEV_BASELINE = 0.06; // Radians

        // Multipliers to apply for MegaTag 2 observations
        double LINEAR_STD_DEV_MEGATAG_2_FACTOR = 0.5; // More stable than full 3D solve
        double ANGULAR_STD_DEV_MEGATAG_2_FACTOR =
                Double.POSITIVE_INFINITY; // No rotation data available

        double BUZZ_DEBOUNCE = 0.25;
    }

    /**
     * Represents a camera from its physical position and identified by name, which must be unique.
     *
     * <p>An constant of this enum looks like this <code>
     * NAME("detailed name", {@link Transform3d#Transform3d(double, double, double, Rotation3d) new Transform3d(x, y, z, rotation)}, 1.0, CameraType.LIMELIGHT);
     * </code>
     */
    public enum Camera {
        ;

        private final String name;
        private final Transform3d robotToCamera;
        private final double stdDevFactor;
        private final CameraType type;
        private final TunableBoolean hdrEnabled;

        /**
         * Internal constructor to setup a camera.
         *
         * @param name name of the camera, can be more detailed than its simple enum constant's name
         * @param robotToCamera transformation from the robot origin to the camera's position
         * @param stdDevFactor scalar factor to multiply the camera's standard deviations by
         * @param type the vision software backend used by the camera
         * @param hdrEnabled whether HDR is enabled by default
         */
        private Camera(
                String name,
                Transform3d robotToCamera,
                double stdDevFactor,
                CameraType type,
                boolean hdrEnabled) {
            this.name = name;
            this.robotToCamera = robotToCamera;
            this.stdDevFactor = stdDevFactor;
            this.type = type;
            this.hdrEnabled = Tunables.addBoolean("Vision/Cameras/" + name + "/HDR Enabled", hdrEnabled);
        }

        public String getName() {
            return this.name;
        }

        public Transform3d getRobotToCamera() {
            return this.robotToCamera;
        }

        public double getStdDevFactor() {
            return this.stdDevFactor;
        }

        public CameraType getCameraType() {
            return this.type;
        }

        public boolean isHdrEnabled() {
            return hdrEnabled.get();
        }

        public void setHdrEnabled(boolean enabled) {
            hdrEnabled.set(enabled);
        }
    }

    public enum Pipeline {
        HIGH_SUN(0),
        LOW_SUN(1);

        private final int index;

        private Pipeline(int index) {
            this.index = index;
        }

        public int getIndex() {
            return index;
        }

        private static final Pipeline[] CACHED_VALS = values();

        public static Optional<Pipeline> fromIndex(int index) {
            for (Pipeline pipeline : CACHED_VALS) {
                if (pipeline.getIndex() == index) {
                    return Optional.of(pipeline);
                }
            }
            return Optional.empty();
        }
    }

    /** Represents the vision software backend used by a camera or observation. */
    public enum CameraType {
        /** Limelight lib backend using {@link VisionIOLimelight} */
        LIMELIGHT,
        /** Photon lib backend using {@link VisionIOPhoton} */
        PHOTONVISION,
    }
}
