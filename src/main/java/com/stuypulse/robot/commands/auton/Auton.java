/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.commands.auton;

import com.stuypulse.robot.opmodes.AutonOpMode;

import org.wpilib.command3.Command;
import org.wpilib.util.Alert;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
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
 * @author Aiden Zhang (https://github.com/aidenzhang21345)
 */
public class Auton {
    /** Prevent resource leak warnings */
    private static final List<Alert> failedAutonAlerts = new ArrayList<>();

    public final String name;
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
     * Checks loaded paths and alerts the driver station if any failed to load.
     *
     * @param name The auton name
     * @param paths The loaded paths
     * @param names The requested path names
     * @return Whether every path loaded successfully
     */
    protected static boolean validatePaths(String name, Object[] paths, String[] names) {
        List<String> failed =
                IntStream.range(0, paths.length)
                        .filter(i -> paths[i] == null)
                        .mapToObj(i -> names[i])
                        .toList();

        if (failed.isEmpty()) return true;

        String message =
                switch (failed.size()) {
                    case 1 -> failed.get(0);
                    case 2 -> String.join(" and ", failed);
                    default ->
                            String.join(", ", failed.subList(0, failed.size() - 1))
                                    + ", and "
                                    + failed.getLast();
                };

        Alert alert =
                new Alert(
                        "Failed to load auton " + name,
                        "Auton \"" + name + "\" can not be registered. Failed paths: " + message,
                        Alert.Level.HIGH);
        failedAutonAlerts.add(alert);
        alert.set(true);
        return false;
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
        if (auton != null) AutonOpMode.addAuton(name, this);
    }

    /**
     * Adds this routine to a {@link LoggedNetworkChooser}.
     *
     * @param chooser The chooser that will display this routine
     */
    public final void register(LoggedNetworkChooser<Auton> chooser) {
        if (auton != null) chooser.add(name, this);
    }

    /** Registers this routine as the default with {@link AutonOpMode}'s internal chooser. */
    public final void registerDefault() {
        if (auton != null) AutonOpMode.addDefaultAuton(name, this);
    }

    /**
     * Adds this routine to a {@link LoggedNetworkChooser} as its default option.
     *
     * @param chooser The chooser that will display this routine
     */
    public final void registerDefault(LoggedNetworkChooser<Auton> chooser) {
        if (auton != null) chooser.addDefault(name, this);
    }

    /**
     * @return The auton command to be scheduled
     */
    public Command getCommand() {
        return this.auton;
    }
}
