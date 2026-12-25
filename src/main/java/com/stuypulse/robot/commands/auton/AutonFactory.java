/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.commands.auton;

import org.wpilib.command3.Command;

import com.stuypulse.robot.subsystems.swerve.Swerve;
import com.stuypulse.robot.subsystems.vision.Vision;

/**
 * Class that stores all auton commands. 
 */
public class AutonFactory {
    /** Add robot subsystems into this constructor for easy access when making autons */
    private final Swerve swerve;

    private final Vision vision;

    public AutonFactory(Swerve swerve, Vision vision) {
        this.swerve = swerve;
        this.vision = vision;
    }

    /**
     * This command does a whole load of nothing...
     * -Ivan Chen
     *
     * @return An auton that does nothing
     */
    public Command doNothingAuton() {
        return Command.sequence().named("Do Nothing");
    }
}
