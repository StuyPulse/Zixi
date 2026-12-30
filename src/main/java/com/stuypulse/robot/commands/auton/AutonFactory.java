/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.commands.auton;

import com.stuypulse.robot.subsystems.swerve.Swerve;
import com.stuypulse.robot.subsystems.vision.Vision;

import org.wpilib.command3.Command;

import bline.path.Path;
import com.pathplanner.lib.path.PathPlannerPath;

/**
 * Class that stores all auton commands.
 *
 * <p>Every auton in this class should be a method that returns a {@link Command}.
 *
 * <p>To make a auton without paths like characterization routines, such as SysId, make a method
 * that accepts no parameters.
 *
 * <h2>Example:</h2>
 *
 * <pre>{@code
 * public Command doNothingAuton() {
 *     return Command.sequence().named("Do Nothing");
 * }
 * }</pre>
 *
 * <p>To make a method with paths, make a method that accepts either an array of {@link
 * PathPlannerPath}s or an array of {@link Path}s depending on the library the auton is using.
 *
 * <h2>PathPlanner example:</h2>
 *
 * Note that swerve does not actually have a "followPath" method, its just an example. The method
 * you use will depend on what library you are using. For the time being, swerve has none, since
 * PathPlanner still doesn't support Commands v3.
 *
 * <pre>{@code
 * public Command threePath(PathPlannerPath[] paths) {
 *     return Command.sequence(
 *         swerve.followPath(paths[0]),
 *         Command.waitFor(Seconds.of(0.5)),
 *         swerve.followPath(paths[1]),
 *         swerve.followPath(paths[2])
 *     ).named("Three Path");
 * }
 * }</pre>
 *
 * <h2>BLine example:</h2>
 *
 * <pre>{@code
 * public Command threePath(Path[] paths) {
 *     return Command.sequence(
 *             swerve.followPath(paths[0]),
 *             Command.waitFor(Seconds.of(0.25)),
 *             Command.parallel(
 *                     swerve.followPath(paths[1]),
 *                     Command.waitFor(Seconds.of(0.5))
 *             ),
 *             Command.waitFor(Seconds.of(0.1)),
 *             swerve.followPath(paths[2])
 *     ).named("Three Path");
 * }
 * }</pre>
 *
 * <p>For auton registration and scheduling, see {@link com.stuypulse.robot.util.auton.Auton} and
 * {@link com.stuypulse.robot.opmodes.AutonOpMode}.
 *
 * <p>For path loading, command construction, and path displaying, see {@link
 * com.stuypulse.robot.util.auton.BLineAuton} and {@link
 * com.stuypulse.robot.util.auton.PathPlannerAuton}.
 *
 * @see com.stuypulse.robot.util.auton.Auton
 * @see com.stuypulse.robot.util.auton.BLineAuton
 * @see com.stuypulse.robot.util.auton.PathPlannerAuton
 * @see com.stuypulse.robot.opmodes.AutonOpMode
 */
public class AutonFactory {
    /** Inject robot subsystems into this constructor for access when making autons */
    @SuppressWarnings("unused")
    private final Swerve swerve;
    @SuppressWarnings("unused")
    private final Vision vision;

    public AutonFactory(Swerve swerve, Vision vision) {
        this.swerve = swerve;
        this.vision = vision;
    }

    /**
     * This command does a whole load of nothing... -Ivan Chen
     *
     * @return A command that does nothing
     */
    public Command doNothingAuton() {
        return Command.sequence().named("Do Nothing");
    }
}
