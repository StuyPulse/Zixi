/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.stuypulse.robot.util.PeriodicSubsystem;

import org.wpilib.hardware.hal.HAL;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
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
    public void testAllPeriodic() throws Exception {
        final Field subsystemsField =
                PeriodicSubsystem.class.getDeclaredField("subsystemInstances");

        subsystemsField.setAccessible(true);

        final List<?> subsystems = (List<?>) subsystemsField.get(null);

        final Method periodicMethod = PeriodicSubsystem.class.getDeclaredMethod("periodic");
        periodicMethod.setAccessible(true);

        for (Object subsystem : subsystems) {
            periodicMethod.invoke(subsystem);
        }
    }

    @Test
    public void testAllPeriodicAfterScheduler() {
        PeriodicSubsystem.runAllPeriodicAfterScheduler();
    }
}
