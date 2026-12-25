/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.commands.auton;

import com.stuypulse.robot.Robot;
import com.stuypulse.robot.constants.FieldConstants;
import com.stuypulse.robot.util.auton.PathPlannerUtil;

import java.util.function.Function;

import org.wpilib.command3.Command;

import com.pathplanner.lib.path.PathPlannerPath;

/**
 * Implementation of {@link Auton} using PathPlanner paths
 *
 * @author Aiden Zhang (https://github.com/aidenzhang21345)
 */
public class PathPlannerAuton extends Auton {
    private final PathPlannerPath[] paths;

    public PathPlannerAuton(String name, Function<PathPlannerPath[], Command> commandFactory, String... paths) {
        PathPlannerPath[] pathPlannerPaths = PathPlannerUtil.loadPaths(paths);
        super(name, commandFactory.apply(pathPlannerPaths));
        this.paths = pathPlannerPaths;
    }

    @Override
    public void displayPaths() {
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

    @Override
    public void clearPaths() {
        for (PathPlannerPath path : paths) {
            FieldConstants.FIELD_2D.getObject("path: " + path.name).setPoses();
        }
    }
}
