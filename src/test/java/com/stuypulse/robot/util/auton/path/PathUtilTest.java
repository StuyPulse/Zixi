/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.auton.path;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.stuypulse.robot.util.auton.path.PathUtil;

import java.util.List;
import org.junit.jupiter.api.Test;

class PathUtilTest {
    private static final List<String> PATHS =
            List.of("Score Left", "Score Right", "Collect Center", "Drive Away");

    @Test
    void testFindsExactMatch() {
        assertEquals("Score Right", PathUtil.findClosestMatch(PATHS, "Score Right"));
    }

    @Test
    void testFindsPathWithMissingCharacter() {
        assertEquals("Score Left", PathUtil.findClosestMatch(PATHS, "Scor Left"));
    }

    @Test
    void testFindsPathWithExtraCharacter() {
        assertEquals("Collect Center", PathUtil.findClosestMatch(PATHS, "Collect Centerr"));
    }

    @Test
    void testFindsPathWithSubstitutedCharacter() {
        assertEquals("Drive Away", PathUtil.findClosestMatch(PATHS, "Drive Axay"));
    }

    @Test
    void testConsidersCharacterOrder() {
        assertEquals(
                "Score Left",
                PathUtil.findClosestMatch(List.of("Left Score", "Score Left"), "Score Lef"));
    }

    @Test
    void testReturnsEmptyStringForNoPaths() {
        assertEquals("", PathUtil.findClosestMatch(List.of(), "Score Left"));
    }

    @Test
    void testKeepsFirstCandidateWhenDistancesTie() {
        assertEquals(
                "Score Left",
                PathUtil.findClosestMatch(List.of("Score Left", "Score Lift"), "Score Loft"));
    }
}
