/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.auton.path;

import com.stuypulse.robot.util.auton.path.PathUtil.AutonType;

import org.wpilib.driverstation.DriverStationErrors;

import com.pathplanner.lib.path.PathPlannerPath;
import com.pathplanner.lib.util.FileVersionException;
import java.io.FileNotFoundException;
import java.io.IOException;
import org.json.simple.parser.ParseException;

/**
 * Utility methods for loading PathPlanner paths.
 *
 * <p>Loads PathPlanner path (.path) files from the deploy directory based on a list of strings and
 * creates an array of {@link PathPlannerPath}s.
 *
 * <p>Paths are loaded when an auton is constructed. Paths can fail to load for numerous reasons:
 *
 * <ul>
 *   <li>Path file is not found
 *   <li>The path file version is incompatible with the expected version
 *   <li>PathPlannerLib itself failed to parse the path json
 *   <li>Java failed to read or access the file
 *   <li>Completely unknown errors
 * </ul>
 *
 * All of these error sources are logged to the driver station and accounted for separately.
 */
public final class PathPlannerPathLoader {
    private PathPlannerPathLoader() {
        throw new UnsupportedOperationException("This class cannot be instantiated");
    }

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
                            + PathUtil.findClosestMatch(
                                    PathUtil.getPathFileNames(AutonType.PATHPLANNER), pathName)
                            + "\"?",
                    false);
        } catch (ParseException parseE) {
            DriverStationErrors.reportError(
                    "[PathPlanner] " + "PathPlannerLib failed to parse path \"" + pathName + "\"",
                    false);
        } catch (IOException ioE) {
            DriverStationErrors.reportError(
                    "[PathPlanner] " + "Failed to read path \"" + pathName + "\"", false);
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
                            + e.getMessage(),
                    false);
        }

        return null;
    }
}
