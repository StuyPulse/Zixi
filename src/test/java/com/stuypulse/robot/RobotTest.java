/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import com.stuypulse.robot.util.auton.Auton;

import org.wpilib.hardware.hal.HAL;
import org.wpilib.util.Alert;

import java.lang.reflect.Field;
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

    private static final String ALERTS_LIST_FIELD_NAME = "failedAutonAlerts";

    /**
     * Checks if any autons have failed construction via reflection. Specifically targets a field
     * with a name specified by {@link #ALERTS_LIST_FIELD_NAME}, to see if any alerts are created.
     * Will fail if field or class information is out of date.
     */
    @Test
    @EnabledIfEnvironmentVariable(
            named = "CI",
            matches = "true") // uses the property provided by a Github Actions environment
    public void testNoAutonsFail() {
        try {
            Field alertsField = Auton.class.getDeclaredField(ALERTS_LIST_FIELD_NAME);
            alertsField.setAccessible(true); // reflectively open the field
            @SuppressWarnings(
                    "unchecked") // checked by the catch block, no need for instanceof because it
            // has the same effect as the other error
            List<Alert> alerts =
                    (List<Alert>) alertsField.get(null); // get with reflection and cast the value

            assertEquals(0, alerts.size()); // nothing should fail!
        } catch (NoSuchFieldException | ClassCastException e) {
            fail(
                    "This test may be out of date, check the files it accesses and the field name it checks, currently: "
                            + ALERTS_LIST_FIELD_NAME);
        } catch (IllegalAccessException _) {
            throw new IllegalStateException(
                    "Field should've been made accessible before getting it.");
            // this cannot be thrown due to alertsField being set to accessible before .get() is
            // called on it
        }
    }
}
