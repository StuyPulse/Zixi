/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.constants;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;
import org.littletonrobotics.junction.networktables.LoggedNetworkBoolean;

public class GlobalSettingsTest {

    private static final String ENABLED_SUBSYSTEM_TABLE = "/Tuning/Enabled Subsystems/";
    private static final String NT_LOCATION_FIELD_NAME = "key";

    @Test
    public void enabledSubsystemsTest() {
        var enabledSubsystems = GlobalSettings.EnabledSubsystems.class;
        Field logLocationField = null;
        try {
            logLocationField = LoggedNetworkBoolean.class.getDeclaredField(NT_LOCATION_FIELD_NAME);
            logLocationField.setAccessible(true);
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(
                    "Expected "
                            + LoggedNetworkBoolean.class.getName()
                            + " to expose a \""
                            + NT_LOCATION_FIELD_NAME
                            + "\" field",
                    e);
        }
        try {
            for (Field subsystem : enabledSubsystems.getDeclaredFields()) {
                LoggedNetworkBoolean loggedBoolean = (LoggedNetworkBoolean) subsystem.get(null);
                try {
                    String logLocationValue = (String) logLocationField.get(loggedBoolean);
                    assertTrue(
                            logLocationValue.startsWith(ENABLED_SUBSYSTEM_TABLE),
                            subsystem.getName()
                                    + " has key "
                                    + logLocationValue
                                    + ", expected prefix "
                                    + ENABLED_SUBSYSTEM_TABLE);
                } catch (ClassCastException e) {
                    throw new IllegalStateException(
                            NT_LOCATION_FIELD_NAME + " field is not of type String.", e);
                }
            }
            assertTrue(
                    enabledSubsystems.getDeclaredFields().length > 0,
                    enabledSubsystems.getName() + " has no fields");
        } catch (IllegalAccessException e) {
            if (!enabledSubsystems.isInterface()) {
                throw new IllegalStateException(
                        enabledSubsystems.getName() + " must be an interface.", e);
            } else {
                throw new IllegalStateException(
                        enabledSubsystems.getName()
                                + " is an interface, yet it illegally privatizes fields.",
                        e);
            }
        } catch (ClassCastException e) {
            throw new IllegalStateException(
                    enabledSubsystems.getName()
                            + " should only declare fields of type "
                            + LoggedNetworkBoolean.class.getName(),
                    e);
        }
    }
}
