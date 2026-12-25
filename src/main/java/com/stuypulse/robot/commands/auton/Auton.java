/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.commands.auton;

import com.stuypulse.robot.opmodes.AutonOpMode;

import org.wpilib.command3.Command;

import org.littletonrobotics.junction.networktables.LoggedNetworkChooser;

/**
 * A named autonomous routine containing a {@link Command}.
 *
 * <p>Create autons in {@code Robot.configureAutons()} using commands built by {@link AutonFactory}.
 * Each auton has a name and a command to execute during autonomous.
 *
 * <p>Use {@link #register()} or {@link #registerDefault()} to register the auton with {@link
 * AutonOpMode}'s internal chooser. To register it with a custom {@link LoggedNetworkChooser}, pass
 * the chooser to {@link #register(LoggedNetworkChooser)} or {@link
 * #registerDefault(LoggedNetworkChooser)}.
 *
 * <p>{@link com.stuypulse.robot.opmodes.AutonOpMode} schedules the selected command when autonomous
 * starts.
 *
 * <p>For an auton without paths, construct an {@link Auton} directly.
 *
 * <h2>Example</h2>
 *
 * <pre>{@code
 * AutonFactory factory = new AutonFactory(swerve, vision);
 *
 * Auton doNothingAuton = new Auton("Do Nothing", factory.doNothingAuton());
 * doNothingAuton.registerDefault();
 * }</pre>
 *
 * <p>For autons that load and display paths, see {@link BLineAuton} and {@link PathPlannerAuton}.
 *
 * @see AutonFactory
 * @see AutonOpMode
 * 
 * @author Aiden Zhang (https://github.com/aidenzhang21345)
 */
public class Auton {
    private final String name;
    private final Command auton;

    /**
     * Creates a named auton from a command.
     *
     * @param name The name of the command, which will be passed in the auton chooser
     * @param auton The command to schedule when the auton is selected
     */
    public Auton(String name, Command auton) {
        this.name = name;
        this.auton = auton;
    }

    /**
     * Display the auton's path trajectories on the field, {@link
     * com.stuypulse.robot.constants.FieldConstants#FIELD_2D} for previewing the auton.
     */
    public void displayPaths() {}

    /**
     * Clear the auton's path trajectories onm the field, {@link
     * com.stuypulse.robot.constants.FieldConstants#FIELD_2D}.
     */
    public void clearPaths() {}

    /** Registers this routine with {@link AutonOpMode}'s internal chooser. */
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

    /** Registers this routine as the default with {@link AutonOpMode}'s internal chooser. */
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
    public final Command getCommand() {
        return this.auton;
    }

    /**
     * @return The name of the auton
     */
    public final String getName() {
        return name;
    }
}
