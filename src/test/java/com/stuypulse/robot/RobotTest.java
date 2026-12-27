/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.stuypulse.robot.util.auton.Auton;

import org.wpilib.hardware.hal.HAL;
import org.wpilib.util.Alert;

import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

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

    /**
     * Checks if any autons have failed construction. It checks to see if any alerts were created in the
     * auton class to indicate if any failures occured. Will fail if any alerts exist.
     */
    @Test
    @EnabledIfEnvironmentVariable(
            named = "CI",
            matches = "true") // uses the property provided by a Github Actions environment
    public void testNoAutonsFail() {
        List<Alert> alerts = Auton.getAutonAlerts();
        assertEquals(0, alerts.size());
    }
}
