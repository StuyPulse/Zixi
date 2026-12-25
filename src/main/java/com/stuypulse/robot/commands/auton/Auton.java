/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.commands.auton;

import com.stuypulse.robot.opmodes.AutonOpMode;

import org.littletonrobotics.junction.networktables.LoggedNetworkChooser;
import org.wpilib.command3.Command;

/**
 * An autonomous routine that can display its selected paths in a {@link
 * org.wpilib.smartdashboard.Field2d}.
 *
 * <p>The selected path disappears when a different auton is selected or when the robot is enabled
 *
 * <p>Define an auton in {@link AutonFactory} and add it to the auton chooser as shown in the
 * example auton in {@link Robot}
 *
 * <p>Auton routines without paths like characterization routines can be constructed using the
 * {@link #noPaths} method
 *
 * @author Aiden Zhang (https://github.com/aidenzhang21345)
 */
public class Auton {
    public final String name;
    private final Command auton;

    public Auton(String name, Command auton) {
        this.name = name;
        this.auton = auton;
    }

    /** Display auton path trajectories on elastic */
    public void displayPaths() {};

    /** Clear auton path trajectories from elastic */
    public void clearPaths() {};

    /**
     * Registers this routine with {@link AutonOpMode}'s internal chooser.
     */
    public final void register() {
        AutonOpMode.addAuton(name, this);
    }

    /**
     * Adds this routine to a {@link LoggedNetworkChooser}.
     *
     * @param chooser The chooser that will display this routine
     */
    public final void register(LoggedNetworkChooser<Auton> chooser) {
        chooser.add(name, this);
    }

    /**
     * Registers this routine as the default with {@link AutonOpMode}'s internal chooser.
     */
    public final void registerDefault() {
        AutonOpMode.addDefaultAuton(name, this);
    }

    /**
     * Adds this routine to a {@link LoggedNetworkChooser} as its default option.
     *
     * @param chooser The chooser that will display this routine
     */
    public final void registerDefault(LoggedNetworkChooser<Auton> chooser) {
        chooser.addDefault(name, this);
    }

    /**
     * @return The auton command to be scheduled
     */
    public Command getCommand() {
        return this.auton;
    };
}
