/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.commands.auton;

import com.stuypulse.robot.Robot;
import com.stuypulse.robot.constants.FieldConstants;
import com.stuypulse.robot.util.auton.BLineUtil;

import org.wpilib.command3.Command;

import bline.field.BLineField;
import bline.path.Path;
import java.util.function.Function;

/**
 * Implementation of {@link Auton} using BLine paths
 *
 * @author Aiden Zhang (https://github.com/aidenzhang21345)
 */
public class BLineAuton extends Auton {
    private final Path[] paths;

    public BLineAuton(String name, Function<Path[], Command> commandFactory, String... paths) {
        Path[] blinePaths = BLineUtil.loadPaths(paths);
        super(name, commandFactory.apply(blinePaths));
        this.paths = blinePaths;
    }

    @Override
    public void displayPaths() {
        for (Path path : paths) {
            path.setFlipped(!Robot.isBlue());
            BLineField.drawPath(FieldConstants.FIELD_2D, path);
        }
    }

    @Override
    public void clearPaths() {
        for (Path path : paths) {
            FieldConstants.FIELD_2D
                    .getObject(BLineField.drawPath(FieldConstants.FIELD_2D, path))
                    .setPoses();
        }
    }
}
