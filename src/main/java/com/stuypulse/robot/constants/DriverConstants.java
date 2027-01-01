/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.constants;

import static org.wpilib.units.Units.DegreesPerSecond;
import static org.wpilib.units.Units.MetersPerSecond;
import static org.wpilib.units.Units.MetersPerSecondPerSecond;
import static org.wpilib.units.Units.Seconds;

import org.wpilib.units.measure.AngularVelocity;
import org.wpilib.units.measure.LinearAcceleration;
import org.wpilib.units.measure.LinearVelocity;
import org.wpilib.units.measure.Time;

public interface DriverConstants {

    public interface Driver {
        int CONTROLLER_0 = 0;
        double BUZZ_TIME = 1.0;
        double BUZZ_INTENSITY = 1.0;

        /**
         * Default settings for {@link
         * com.stuypulse.robot.util.swerve.SwerveTranslationInputProcessor}.
         *
         * @see
         *     com.stuypulse.robot.util.swerve.SwerveTranslationInputProcessor#getDefaultProcessor(org.wpilib.command3.button.CommandGamepad)
         * @see
         *     com.stuypulse.robot.commands.subsystems.SwerveCommands#joystickDrive(com.stuypulse.robot.subsystems.swerve.Swerve,
         *     org.wpilib.command3.button.CommandGamepad)
         */
        public interface Translation {
            double DEADBAND = 0.05;
            Time LOW_PASS_TIME_CONSTANT = Seconds.of(0.05);
            int POWER = 2;
        }

        /**
         * Default settings for {@link
         * com.stuypulse.robot.util.swerve.SwerveRotationInputProcessor}.
         *
         * @see
         *     com.stuypulse.robot.util.swerve.SwerveRotationInputProcessor#getDefaultProcessor(org.wpilib.command3.button.CommandGamepad)
         * @see
         *     com.stuypulse.robot.commands.subsystems.SwerveCommands#joystickDrive(com.stuypulse.robot.subsystems.swerve.Swerve,
         *     org.wpilib.command3.button.CommandGamepad)
         */
        public interface Rotation {
            double DEADBAND = 0.05;
            Time LOW_PASS_TIME_CONSTANT = Seconds.of(0.05);
            int POWER = 2;
        }
    }

    public interface DriveConstraints {
        //TODO: FIND REAL CONSTANTS
        LinearVelocity MAX_VELOCITY = MetersPerSecond.of(4.16);

        AngularVelocity MAX_ANGULAR_VEL = DegreesPerSecond.of(300.0);

        LinearAcceleration MAX_ACCEL = MetersPerSecondPerSecond.of(15.0);
    }
}
