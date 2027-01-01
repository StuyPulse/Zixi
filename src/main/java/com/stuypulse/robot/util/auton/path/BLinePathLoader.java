/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.auton.path;

import com.stuypulse.robot.util.auton.path.PathUtil.AutonType;

import org.wpilib.driverstation.DriverStationErrors;

import bline.path.Path;
import java.io.FileNotFoundException;
import java.io.IOException;
import org.json.simple.parser.ParseException;

/**
 * Utility methods for loading BLine paths.
 *
 * <p>Loads BLine path (.json) files from the deploy directory based on a list of strings and
 * creates an array of {@link Path}s.
 *
 * <p>Paths are loaded when an auton is constructed. Paths can fail to load for numerous reasons:
 *
 * <ul>
 *   <li>Path file is not found
 *   <li>BLine Lib itself failed to parse the path json
 *   <li>Java failed to read or access the file
 *   <li>Completely unknown errors
 * </ul>
 *
 * All of these error sources are logged to the driver station and accounted for separately.
 *
 * @author Taryn Huang (https://github.com/7arymisu)
 */
public final class BLinePathLoader {
    private BLinePathLoader() {
        throw new UnsupportedOperationException("This class cannot be instantiated");
    }

    /**
     * Loads multiple BLine paths in the order given. Each name is passed to {@link #load(String)}.
     *
     * <p>If a path cannot be loaded or found, an error is reported to the Driver Station, and null
     * is returned in the corresponding position.
     *
     * @param paths BLine path names to load
     * @return The corresponding paths, where entries that fail to load are {@code null}
     */
    public static Path[] loadPaths(String... paths) {
        Path[] output = new Path[paths.length];
        for (int i = 0; i < paths.length; i++) {
            output[i] = load(paths[i]);
        }
        return output;
    }

    /**
     * Loads a BLine path by name.
     *
     * <p>If the path cannot be loaded or found, an error is reported to the Driver Station, and
     * null is returned.
     *
     * @param pathName BLine path name
     * @return The loaded path, or {@code null} if not found
     */
    public static Path load(String pathName) {
        try {
            Path path = new Path(pathName);
            return path;
        } catch (IllegalArgumentException e) {
            Throwable cause = e.getCause();

            switch (cause) {
                case FileNotFoundException _ -> {
                    DriverStationErrors.reportError(
                            "[BLine] "
                                    + "Path \""
                                    + pathName
                                    + "\" not found. Did you mean \""
                                    + PathUtil.findClosestMatch(
                                            PathUtil.getPathFileNames(AutonType.BLINE), pathName)
                                    + "\"?",
                            false);
                }
                case ParseException _ -> {
                    DriverStationErrors.reportError(
                            "[BLine] " + "BLine Lib failed to parse path \"" + pathName + "\"",
                            false);
                }
                case IOException _ -> {
                    DriverStationErrors.reportError(
                            "[BLine] " + "Failed to read path \"" + pathName + "\"", false);
                }
                case null, default -> {
                    DriverStationErrors.reportError(
                            "[BLine] "
                                    + "Unknown exception; failed to load path \""
                                    + pathName
                                    + "\": "
                                    + e.getMessage(),
                            false);
                }
            }
        }
        return null;
    }
}
