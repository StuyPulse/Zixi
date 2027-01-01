/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util;

import static org.wpilib.units.Units.Seconds;

import org.wpilib.system.Timer;
import org.wpilib.units.measure.Time;

/**
 * An asymmetric debouncer for boolean streams that uses independent durations between rising edge
 * (false -> true) and falling edge (true -> false) transitions.
 *
 * <p>Similar to {@link org.wpilib.math.filter.Debouncer} with {@link
 * org.wpilib.math.filter.Debouncer.DebounceType#BOTH}, that allows rising and falling edge
 * transitions to be evaluated against different time thresholds.
 */
public class AsymmetricDebouncer {
    private double riseTimeSeconds;
    private double fallTimeSeconds;
    private final Timer timer;
    private boolean baseline;

    /**
     * Constructs an AsymmetricDebouncer.
     *
     * @param riseSeconds The time, in seconds, that the input must remain true to transition to
     *     true
     * @param fallSeconds The time, in seconds, that the input must remain false to transition to
     *     false
     */
    public AsymmetricDebouncer(double riseSeconds, double fallSeconds) {
        riseTimeSeconds = riseSeconds;
        fallTimeSeconds = fallSeconds;
        timer = Timer.createStarted();
        baseline = false;
    }

    /**
     * Constructs an AsymmetricDebouncer.
     *
     * @param riseTime The time that the input must remain true to transition to true
     * @param fallTime The time that the input must remain false to transition to false
     */
    public AsymmetricDebouncer(Time riseTime, Time fallTime) {
        this(riseTime.in(Seconds), fallTime.in(Seconds));
    }

    /**
     * Applies the debouncer to the input stream.
     *
     * @param input The current value of the input stream
     * @return The debounced value of the input stream
     */
    public boolean calculate(boolean input) {
        if (input == baseline) {
            // no change from current output, reset the timer
            timer.reset();
        } else {
            double requiredTime = input ? riseTimeSeconds : fallTimeSeconds;
            if (timer.hasElapsed(requiredTime)) {
                baseline = input;
                timer.reset();
            }
        }
        return baseline;
    }

    /**
     * Sets new durations, in seconds, of the debouncer.
     *
     * @param riseTimeSeconds The time, in seconds, the value must differ from baseline for the
     *     filtered value to change from false to true
     * @param fallTimeSeconds The time, in seconds, the value must differ from the baseline for the
     *     filtered value to change from true to false
     */
    public void setDebounceTime(double riseTimeSeconds, double fallTimeSeconds) {
        this.riseTimeSeconds = riseTimeSeconds;
        this.fallTimeSeconds = fallTimeSeconds;
    }

    /**
     * Sets new durations of the debouncer.
     *
     * @param riseTime The time the value must differ from baseline for the filtered value to change
     *     from false to true
     * @param fallTime The time the value must differ from the baseline for the filtered value to
     *     change from true to false
     */
    public void setDebounceTime(Time riseTime, Time fallTime) {
        setDebounceTime(riseTime.in(Seconds), fallTime.in(Seconds));
    }

    /**
     * Gets the time, in seconds, of the rising edge duration.
     *
     * @return The number of seconds the value must change from baseline for the filtered value to
     *     change from false to true
     */
    public double getRiseTimeSeconds() {
        return this.riseTimeSeconds;
    }

    /**
     * Gets the time of the rising edge duration.
     *
     * @return The time the value must change from baseline for the filtered value to change from
     *     false to true
     */
    public Time getRiseTime() {
        return Seconds.of(riseTimeSeconds);
    }

    /**
     * Gets the time, in seconds, of the falling edge duration.
     *
     * @return The number of seconds the value must change from baseline for the filtered value to
     *     change from true to false
     */
    public double getFallTimeSeconds() {
        return this.fallTimeSeconds;
    }

    /**
     * Gets the time of the falling edge duration.
     *
     * @return The time the value must change from baseline for the filtered value to change from
     *     true to false
     */
    public Time getFallTime() {
        return Seconds.of(fallTimeSeconds);
    }
}
