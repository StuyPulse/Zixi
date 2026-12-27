/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.auton;

import com.stuypulse.robot.Robot;
import com.stuypulse.robot.constants.FieldConstants;
import com.stuypulse.robot.util.auton.path.PathPlannerPathLoader;

import org.wpilib.command3.Command;

import com.pathplanner.lib.path.PathPlannerPath;
import java.util.function.Function;

/**
 * An {@link Auton} that loads and displays PathPlanner paths.
 *
 * <p>Construct this auton in {@code Robot.configureAutons()} with a name, a command factory method,
 * and the path names in the order the factory expects. The constructor loads the PathPlanner paths
 * and passes the resulting {@link PathPlannerPath} array to the factory method.
 *
 * <p>The auton stores the loaded paths for field visualization and the generated command for
 * autonomous execution. Register it using the methods inherited from {@link Auton}.
 *
 * <h2>Example</h2>
 *
 * <pre>{@code
 * AutonFactory factory = new AutonFactory(swerve, vision);
 *
 * PathPlannerAuton threePathPathPlanner = new PathPlannerAuton("Three Path PathPlanner", factory::threePath, "Start", "Middle", "End");
 * threePathPathPlanner.register();
 * }</pre>
 *
 * <p>This class loads PathPlanner paths by name and passes them to auton factory methods, which
 * construct the corresponding {@link Command}. When an auton is selected, the loaded paths are used
 * to display a field preview on {@link com.stuypulse.robot.constants.FieldConstants#FIELD_2D},
 * which can be viewed on any dashboard.
 *
 * @see com.stuypulse.robot.commands.auton.AutonFactory
 * @see PathPlannerPathLoader
 * @author Aiden Zhang (https://github.com/aidenzhang21345)
 * @author Faizaan (https://github.com/Faizaan-J)
 */
public class PathPlannerAuton extends Auton {
    private final PathPlannerPath[] paths;

    /**
     * Loads PathPlanner paths and passes them to the command factory in the order specified.
     *
     * @param name The name of the command, which will be passed in the auton chooser
     * @param commandFactory A function that builds the {@link Command} from the loaded paths
     * @param paths The names of the PathPlanner paths used in the auton command
     */
    public PathPlannerAuton(
            String name, Function<PathPlannerPath[], Command> commandFactory, String... paths) {
        PathPlannerPath[] loadedPaths = PathPlannerPathLoader.loadPaths(paths);

        boolean allPathsSuccessful = validatePaths(name, loadedPaths, paths);
        Command auton = allPathsSuccessful ? commandFactory.apply(loadedPaths) : null;
        super(name, auton);
        this.paths = loadedPaths;
    }

    /** {@inheritDoc} */
    @Override
    public void displayPaths() {
        if (getCommand() == null) return;
        for (PathPlannerPath path : paths) {
            FieldConstants.FIELD_2D
                    .getObject("path: " + path.name)
                    .setPoses(
                            Robot.isBlue()
                                    ? path.getPathPoses()
                                    : FieldConstants.transformToOppositeAlliance(
                                            path.getPathPoses()));
        }
    }

    /** {@inheritDoc} */
    @Override
    public void clearPaths() {
        if (getCommand() == null) return;
        for (PathPlannerPath path : paths) {
            FieldConstants.FIELD_2D.getObject("path: " + path.name).setPoses();
        }
    }
}
