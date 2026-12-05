/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util;

import static org.wpilib.units.Units.Seconds;

import org.wpilib.system.Timer;
import org.wpilib.units.measure.Time;

/**
 * Reimplementation of {@link org.wpilib.math.filter.Debouncer} 
 * with a {@link org.wpilib.math.filter.Debouncer.DebounceType#BOTH} that allows for two different
 * rising and falling edge times.
 */
public class DualDebouncer {
    private final double riseTime;
    private final double fallTime;
    private final Timer timer = new Timer();
    private boolean baseline = false;

    /**
     * Instantiates a DualDebouncer.
     * @param riseSeconds The time, in seconds, that the input must remain true to transition to true
     * @param fallSeconds The time, in seconds, that the input must remain false to transition to false
     */
    public DualDebouncer(double riseSeconds, double fallSeconds) {
        riseTime = riseSeconds;
        fallTime = fallSeconds;
        timer.start();
    }

    /**
     * Instantiates a DualDebouncer.
     * @param riseTime The time that the input must remain true to transition to true
     * @param fallTime The time that the input must remain false to transition to false
     */
    public DualDebouncer(Time riseTime, Time fallTime) {
        this(riseTime.in(Seconds), fallTime.in(Seconds));
    }

    /**
     * Applies the debouncer to the input stream.
     * @param input The current value of the input stream
     * @return The debounced value of the input stream
     */
    public boolean calculate(boolean input) {
        if (input == baseline) {
            // no change from current output, reset the timer
            timer.reset();
        } else {
            double requiredTime = input ? riseTime : fallTime;
            if (timer.hasElapsed(requiredTime)) {
                baseline = input;
                timer.reset();
            }
        }
        return baseline;
    }
}
