/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.auton;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class AutonUtilTest {
    private static final List<String> PATHS =
            List.of("Score Left", "Score Right", "Collect Center", "Drive Away");

    @Test
    void testFindsExactMatch() {
        assertEquals("Score Right", AutonUtil.findClosestMatch(PATHS, "Score Right"));
    }

    @Test
    void testFindsPathWithMissingCharacter() {
        assertEquals("Score Left", AutonUtil.findClosestMatch(PATHS, "Scor Left"));
    }

    @Test
    void testFindsPathWithExtraCharacter() {
        assertEquals("Collect Center", AutonUtil.findClosestMatch(PATHS, "Collect Centerr"));
    }

    @Test
    void testFindsPathWithSubstitutedCharacter() {
        assertEquals("Drive Away", AutonUtil.findClosestMatch(PATHS, "Drive Axay"));
    }

    @Test
    void testConsidersCharacterOrder() {
        assertEquals(
                "Score Left",
                AutonUtil.findClosestMatch(List.of("Left Score", "Score Left"), "Score Lef"));
    }

    @Test
    void testReturnsEmptyStringForNoPaths() {
        assertEquals("", AutonUtil.findClosestMatch(List.of(), "Score Left"));
    }

    @Test
    void testKeepsFirstCandidateWhenDistancesTie() {
        assertEquals(
                "Score Left",
                AutonUtil.findClosestMatch(List.of("Score Left", "Score Lift"), "Score Loft"));
    }
}
