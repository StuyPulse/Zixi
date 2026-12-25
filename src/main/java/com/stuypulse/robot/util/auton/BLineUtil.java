/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.auton;

import com.stuypulse.robot.commands.auton.BLineAuton;
import com.stuypulse.robot.util.auton.AutonUtil.AutonType;

import org.wpilib.driverstation.DriverStationErrors;

import bline.path.Path;
import java.io.FileNotFoundException;
import java.io.IOException;
import org.json.simple.parser.ParseException;

/**
 * Utility methods for loading BLine paths and registering autonomous routines.
 *
 * <p>Loads BLine path (.json) files from the deploy directory and builds named autonomous routines
 * from those paths.
 *
 * <h2>Usage</h2>
 *
 * <p>For example, inside {@link com.stuypulse.robot.Robot#configureAutons()}, you can create a
 * {@link BLineConfig}, pass in the auton name, factory method, and path names, then register it
 * with {@link AutonOpMode} via {@link BLineConfig#register()}.
 *
 * <pre>{@code
 * AutonFactory factory = new AutonFactory(swerve);
 *
 * BLineConfig scoreAutonConfig = new BLineConfig(
 *                 "Score",
 *                 factory::score,
 *                 "Score Path");
 *
 * scoreAutonConfig.register();
 * }</pre>
 *
 * <p>The factory method receives the loaded paths in the order listed and returns a {@link
 * BLineAuton}. Use {@link BLineConfig#register()} for a regular option, or {@link
 * BLineConfig#registerDefault()} for the chooser's default option. A config can also register
 * directly with a {@link LoggedNetworkChooser} when a custom chooser is used. The methods without a
 * chooser register the routine with {@link AutonOpMode}.
 *
 * <p>Path names are checked when the configuration is created. Missing paths are reported to the
 * Driver Station with a suggested closest match when one is available.
 *
 * @author Taryn Huang (https://github.com/7arymisu)
 */
public final class BLineUtil {
    private BLineUtil() {}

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
                                    + AutonUtil.findClosestMatch(
                                            AutonUtil.getPathFileNames(AutonType.BLINE), pathName)
                                    + "\"?",
                            false);
                }
                case ParseException _ -> {
                    DriverStationErrors.reportError(
                        "[BLine] "
                        + "BLine Lib failed to parse path \""
                        + pathName
                        + "\"",
                        false);
                }
                case IOException _ -> {
                    DriverStationErrors.reportError(
                        "[BLine] "
                        + "Failed to read path \""
                        + pathName
                        + "\"",
                    false);
                }
                default -> {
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
