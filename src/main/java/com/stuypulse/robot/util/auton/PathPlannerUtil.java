/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.auton;

import com.stuypulse.robot.commands.auton.PathPlannerAuton;
import com.stuypulse.robot.util.auton.AutonUtil.AutonType;

import org.wpilib.driverstation.DriverStationErrors;
import org.json.simple.parser.ParseException;

import com.pathplanner.lib.path.PathPlannerPath;
import com.pathplanner.lib.util.FileVersionException;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Utility methods for loading PathPlanner paths and registering autonomous routines.
 *
 * <p>Loads PathPlanner path (.path) files from the deploy directory and builds named autonomous
 * routines from those paths.
 *
 * <h2>Usage</h2>
 *
 * <p>For example, inside {@link com.stuypulse.robot.Robot#configureAutons()}, you can create a
 * {@link PathPlannerConfig}, pass in the auton name, factory method, and path names, then register
 * it with {@link AutonOpMode} via {@link PathPlannerConfig#register()}.
 *
 * <pre>{@code
 * AutonFactory factory = new AutonFactory(swerve);
 *
 * PathPlannerConfig scoreAutonConfig = new PathPlannerConfig(
 *                 "Score",
 *                 factory::score,
 *                 "Score Path");
 *
 * scoreAutonConfig.register();
 * }</pre>
 *
 * <p>The factory method receives the loaded paths in the order listed and returns a {@link
 * PathPlannerAuton}. Use {@link PathPlannerConfig#register()} for a regular option, or {@link
 * PathPlannerConfig#registerDefault()} for the chooser's default option. A config can also register
 * directly with a {@link LoggedNetworkChooser} when a custom chooser is used. The methods without a
 * chooser register the routine with {@link AutonOpMode}.
 *
 * <p>Path names are checked when the configuration is created. Missing paths are reported to the
 * Driver Station with a suggested closest match when one is available.
 */
public final class PathPlannerUtil {
    private PathPlannerUtil() {}

    /**
     * Loads multiple PathPlanner paths in the order given. Each path name is passed to {@link
     * #load(String)}.
     *
     * <p>If a path cannot be loaded or found, an error is reported to the Driver Station, and null
     * is returned in the corresponding position.
     *
     * @param paths PathPlanner path names to load
     * @return The corresponding paths, where entries that fail to load are {@code null}
     */
    public static PathPlannerPath[] loadPaths(String... paths) {
        PathPlannerPath[] output = new PathPlannerPath[paths.length];
        for (int i = 0; i < paths.length; i++) {
            output[i] = load(paths[i]);
        }
        return output;
    }

    /**
     * Loads a PathPlanner path by name.
     *
     * <p>If the path cannot be loaded or found, an error is reported to the Driver Station, and
     * null is returned.
     *
     * @param pathName PathPlanner path name
     * @return The loaded path, or {@code null} if not found
     */
    public static PathPlannerPath load(String pathName) {
        try {
            PathPlannerPath path = PathPlannerPath.fromPathFile(pathName);
            return path;
        } catch (FileNotFoundException notFoundE) {
            DriverStationErrors.reportError(
                        "[PathPlanner] "
                        + "Path \""
                                + pathName
                                + "\" not found. Did you mean \""
                                + AutonUtil.findClosestMatch(
                                        AutonUtil.getPathFileNames(AutonType.PATHPLANNER), pathName)
                                + "\"?",
                        false);
        } catch (ParseException parseE) {
            DriverStationErrors.reportError(
                "[PathPlanner] "
                + "PathPlannerLib failed to parse path \""
                + pathName
                + "\"",
                false);
        } catch (IOException ioE) {
            DriverStationErrors.reportError(
                "[PathPlanner] "
                + "Failed to read path \""
                + pathName
                + "\"",
                false);
        } catch (FileVersionException fileVerE) {
            DriverStationErrors.reportError(
                "[PathPlanner] "
                + "Version mismatch detected for path \""
                + pathName
                + "\": "
                + fileVerE.getMessage(),
                false);
        } catch (Exception e) {
            DriverStationErrors.reportError(
                "[PathPlanner] "
                + "Unknown exception; failed to load path \""
                + pathName
                + "\": "
                + e.getMessage()
            , false);
        }

        return null;
    }
}
