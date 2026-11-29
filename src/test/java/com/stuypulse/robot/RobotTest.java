/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.wpilib.hardware.hal.HAL;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class RobotTest {
    private Robot robot;

    @BeforeAll
    public void setup() {
        assert HAL.initialize();
        robot = new Robot();
    }

    @AfterAll
    public void teardown() {
        robot.close();
    }

    @Test
    public void testRobotConstruction() {
        assertNotNull(robot);
    }

    @Test
    public void testRobotPeriodic() {
        robot.robotPeriodic();
    }
}
