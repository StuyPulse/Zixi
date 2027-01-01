/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.auton.path;

import org.wpilib.driverstation.DriverStationErrors;
import org.wpilib.system.Filesystem;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Shared utilities for discovering and comparing autonomous path names. */
public final class PathUtil {
    private PathUtil() {
        throw new UnsupportedOperationException("This class cannot be instantiated");
    }

    /** Represents a supported autonomous path format and its location in the deploy directory. */
    public enum AutonType {
        PATHPLANNER("pathplanner/paths", "path"),
        BLINE("bline/autos/paths", "json");

        private final String directory;
        private final String extension;

        private AutonType(String directory, String extension) {
            this.directory = directory;
            this.extension = extension;
        }

        /**
         * Gets the path directory relative to the deploy directory.
         *
         * @return The path directory relative to the deploy directory
         */
        public String getDirectory() {
            return directory;
        }

        /**
         * Gets the file extension used by this autonomous format, without a leading dot.
         *
         * @return The file extension used by this autonomous format, without a leading dot
         */
        public String getExtension() {
            return extension;
        }
    }

    private static void reportError(String message, AutonType autonType) {
        DriverStationErrors.reportError("[PathUtil (" + autonType + ")] " + message, false);
    }

    /**
     * Lists the available path names for an autonomous format.
     *
     * @param autonType The auton type to search for determining which auton directory and file
     *     extension to search
     * @return Sorted path names without their file extensions. Returns an empty list if the
     *     directory cannot be read, in which case an error is reported to the Driver Station
     */
    public static List<String> getPathFileNames(AutonType autonType) {
        File pathsDir = new File(Filesystem.getDeployDirectory(), autonType.getDirectory());

        ArrayList<String> fileList = new ArrayList<>();
        try (DirectoryStream<Path> stream =
                Files.newDirectoryStream(pathsDir.toPath(), "*." + autonType.getExtension())) {
            for (Path file : stream) {
                String name = file.getFileName().toString();
                fileList.add(
                        name.substring(0, name.length() - autonType.getExtension().length() - 1));
            }
        } catch (NoSuchFileException err) {
            reportError("Path directory not found: \"" + pathsDir + "\"", autonType);
        } catch (DirectoryIteratorException err) {
            fileList.clear();
            reportError(
                    "Failed to iterate path directory \"" + pathsDir + "\": " + err.getCause(),
                    autonType);
        } catch (IOException err) {
            fileList.clear();
            reportError("Failed to read path directory \"" + pathsDir + "\": " + err, autonType);
        }
        Collections.sort(fileList);
        return fileList;
    }

    /**
     * Finds the path name with the smallest Levenshtein distance from an input.
     *
     * @param paths The possible path names to compare
     * @param input The path name to match
     * @return The closest candidate, or an empty string when no candidate is selected
     */
    public static String findClosestMatch(List<String> paths, String input) {
        int closestDistance = Integer.MAX_VALUE;
        String matching = "";

        for (String path : paths) {
            int distance = levenshteinDistance(path, input);
            if (distance < closestDistance) {
                closestDistance = distance;
                matching = path;
            }
        }
        return matching;
    }

    /**
     * Uses Levenshtein distance to calculate the number of single-character changes needed to turn
     * the first string into the second one, in order to check how similar a string is to the other.
     *
     * @param first The first string
     * @param second The second string
     * @return The Levenshtein distance
     * @see <a href="https://en.wikipedia.org/wiki/Levenshtein_distance">Levenshtein Distance -
     *     Wikipedia</a>
     * @see <a
     *     href="https://medium.com/@erayaraz10/the-levenshtein-distance-algorithm-cf6407d25d16">The
     *     Levenshtein Distance Algorithm - Medium</a>
     */
    private static int levenshteinDistance(String first, String second) {
        int[] previous = new int[second.length() + 1];
        int[] current = new int[second.length() + 1];
        for (int secondIndex = 0; secondIndex <= second.length(); secondIndex++) {
            previous[secondIndex] = secondIndex;
        }

        for (int firstIndex = 1; firstIndex <= first.length(); firstIndex++) {
            current[0] = firstIndex;
            for (int secondIndex = 1; secondIndex <= second.length(); secondIndex++) {
                int substitutionCost =
                        first.charAt(firstIndex - 1) == second.charAt(secondIndex - 1) ? 0 : 1;
                current[secondIndex] =
                        Math.min(
                                Math.min(previous[secondIndex] + 1, current[secondIndex - 1] + 1),
                                previous[secondIndex - 1] + substitutionCost);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[second.length()];
    }
}
