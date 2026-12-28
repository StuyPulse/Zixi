/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.auton;

import com.stuypulse.robot.Robot;
import com.stuypulse.robot.constants.FieldConstants;
import com.stuypulse.robot.util.auton.path.BLinePathLoader;

import org.wpilib.command3.Command;

import bline.field.BLineField;
import bline.path.Path;
import java.util.function.Function;

/**
 * An {@link Auton} that loads and displays BLine paths.
 *
 * <p>Construct this auton in {@code Robot.configureAutons()} with a name, a command factory method,
 * and the path names in the order the factory expects. The constructor loads the BLine paths and
 * passes the resulting {@link Path} array to the factory method.
 *
 * <p>The auton stores the loaded paths for field visualization and the generated command for
 * autonomous execution. Register it using the methods inherited from {@link Auton}.
 *
 * <h2>Example</h2>
 *
 * <pre>{@code
 * AutonFactory factory = new AutonFactory(swerve, vision);
 *
 * BLineAuton threePathBLine = new BLineAuton("Three Path BLine", factory::threePath, "Start", "Middle", "End");
 * threePathBLine.register();
 * }</pre>
 *
 * <p>This class loads BLine paths by name and passes them to auton factory methods, which construct
 * the corresponding {@link Command}. When an auton is selected, the loaded paths are used to
 * display a field preview on {@link com.stuypulse.robot.constants.FieldConstants#FIELD_2D}, which
 * can be viewed on any dashboard.
 *
 * @see com.stuypulse.robot.commands.auton.AutonFactory
 * @see BLinePathLoader
 * @author Aiden Zhang (https://github.com/aidenzhang21345)
 * @author Faizaan (https://github.com/Faizaan-J)
 */
public class BLineAuton extends Auton {
    private final Path[] paths;

    /**
     * Loads BLine paths and passes them to the command factory in the order specified.
     *
     * @param name The name of the command, which will be passed in the auton chooser
     * @param commandFactory A function that builds the {@link Command} from the loaded paths
     * @param paths The names of the BLine paths used in the auton command
     */
    public BLineAuton(String name, Function<Path[], Command> commandFactory, String... paths) {
        Path[] loadedPaths = BLinePathLoader.loadPaths(paths);

        boolean allPathsSuccessful = validatePaths(name, loadedPaths, paths);
        Command auton = allPathsSuccessful ? commandFactory.apply(loadedPaths) : null;
        super(name, auton);
        this.paths = loadedPaths;
    }

    /** {@inheritDoc} */
    @Override
    public void displayPaths() {
        if (getCommand() == null) return;
        for (Path path : paths) {
            path.setFlipped(!Robot.isBlue());
            BLineField.drawPath(FieldConstants.FIELD_2D, path);
        }
    }

    /** {@inheritDoc} */
    @Override
    public void clearPaths() {
        if (getCommand() == null) return;
        for (Path path : paths) {
            FieldConstants.FIELD_2D
                    .getObject(BLineField.drawPath(FieldConstants.FIELD_2D, path))
                    .setPoses();
        }
    }
}
