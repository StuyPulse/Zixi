/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.auton;

import com.stuypulse.robot.commands.auton.AutonFactory;
import com.stuypulse.robot.opmodes.AutonOpMode;

import org.wpilib.command3.Command;
import org.wpilib.util.Alert;

import java.util.ArrayList;
import java.util.List;
import org.littletonrobotics.junction.networktables.LoggedNetworkChooser;

/**
 * A named autonomous routine containing a {@link Command}.
 *
 * <p>Create autons in {@code Robot.configureAutons()} using commands built by {@link
 * com.stuypulse.robot.commands.auton.AutonFactory}. Each auton has a name and a command to execute
 * during autonomous.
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
 * @author Faizaan (https://github.com/Faizaan-J)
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
     * @param <T> The type of path, whether its a BLine {@link bline.path.Path} or a PathPlanner
     *     {@link com.pathplanner.lib.path.PathPlannerPath}.
     * @param name The auton name
     * @param paths The loaded paths
     * @param names The requested path names
     * @return Whether every path loaded successfully
     */
    protected static <T> boolean validatePaths(String name, T[] paths, String[] names) {
        int pathFailureCount = 0;
        for (int i = 0; i < paths.length; i++) {
            T path = paths[i];
            if (path == null) {
                pathFailureCount++;
                String pathName = names[i];

                Alert alert =
                        new Alert(
                                "Failed to load auton " + name,
                                "Path \"" + pathName + "\" failed to load.",
                                Alert.Level.HIGH);
                alert.set(true);
                failedAutonAlerts.add(alert);
            }
        }

        if (pathFailureCount == 0) return true;
        return false;
    }

    /**
     * In RobotTest.java, it tests to make sure that no autons fail to load when in a CI context. To
     * do this, it checks the amount of alerts. If its zero, then this indicates that all autons
     * loaded properly; otherwise some must have failed.
     *
     * @return The number of auton alerts
     */
    public static int getNumberOfAutonAlerts() {
        return failedAutonAlerts.size();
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
