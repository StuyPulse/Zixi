/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.swerve;

import static org.wpilib.units.Units.MetersPerSecond;
import static org.wpilib.units.Units.MetersPerSecondPerSecond;
import static org.wpilib.units.Units.Seconds;

import com.stuypulse.robot.constants.DriverConstants;
import com.stuypulse.robot.constants.GlobalSettings;

import org.wpilib.command3.button.CommandGamepad;
import org.wpilib.math.filter.LinearFilter;
import org.wpilib.math.filter.SlewRateLimiter;
import org.wpilib.math.geometry.Translation2d;
import org.wpilib.math.util.MathUtil;
import org.wpilib.units.measure.LinearAcceleration;
import org.wpilib.units.measure.LinearVelocity;
import org.wpilib.units.measure.Time;

/**
 * Processes driver joystick input into a filtered swerve translation velocity vector.
 *
 * <p>This is intended to replace StuyLib's VStream and Filters and use pure WPILib and Java.
 *
 * <p>Each update processes the left joystick input in the following order:
 *
 * <ul>
 *   <li>Converts the left joystick axes into a translation vector
 *   <li>Applies a deadband to each axis
 *   <li>Applies a power curve to the vector magnitude
 *   <li>Limits the vector magnitude to 1
 *   <li>Scales the vector to the maximum linear velocity
 *   <li>Limits acceleration on each axis
 *   <li>Applies a low-pass filter to each axis
 * </ul>
 *
 * <p>Call {@link #update()} once per scheduler cycle, then use {@link #get()} to retrieve the
 * processed velocity.
 *
 * @author Faizaan (https://github.com/Faizaan-J)
 */
public class SwerveTranslationInputProcessor {
    private final CommandGamepad controller;
    private final double deadband;
    private final double power;

    private final double maxVelocityMetersPerSecond;

    private final SlewRateLimiter xRateLimiter;
    private final SlewRateLimiter yRateLimiter;

    private final LinearFilter xLowPassFilter;
    private final LinearFilter yLowPassFilter;

    /** The speed vector after the full processing and filtering. */
    private Translation2d processedSpeed;

    /**
     * Constructs a new SwerveTranslationInputProcessor with the specified parameters.
     *
     * @param controller The controller to read input from
     * @param deadband The deadband to apply to the input (0-1)
     * @param power The power to apply to the input
     * @param maxVelocityMetersPerSecond The maximum velocity, in meters per second, to scale the
     *     input to
     * @param maxAccelerationMetersPerSecondSquared The maximum acceleration, in meters per second
     *     squared, to apply to the input
     * @param lowPassTimeConstantSeconds The time constant, in seconds, for the low pass filter
     */
    public SwerveTranslationInputProcessor(
            CommandGamepad controller,
            double deadband,
            double power,
            double maxVelocityMetersPerSecond,
            double maxAccelerationMetersPerSecondSquared,
            double lowPassTimeConstantSeconds) {
        this.controller = controller;
        this.deadband = deadband;
        this.power = power;
        this.maxVelocityMetersPerSecond = maxVelocityMetersPerSecond;

        this.xRateLimiter = new SlewRateLimiter(maxAccelerationMetersPerSecondSquared);
        this.yRateLimiter = new SlewRateLimiter(maxAccelerationMetersPerSecondSquared);
        this.xLowPassFilter =
                LinearFilter.singlePoleIIR(
                        lowPassTimeConstantSeconds, GlobalSettings.DT.in(Seconds));
        this.yLowPassFilter =
                LinearFilter.singlePoleIIR(
                        lowPassTimeConstantSeconds, GlobalSettings.DT.in(Seconds));

        this.processedSpeed = Translation2d.ZERO;
    }

    /**
     * Constructs a new SwerveTranslationInputProcessor with the specified parameters.
     *
     * @param controller The controller to read input from
     * @param deadband The deadband to apply to the input (0-1)
     * @param power The power to apply to the input
     * @param maxVelocity The maximum linear velocity to scale the input to
     * @param maxAcceleration The maximum acceleration on each axis
     * @param lowPassTimeConstant The time constant for the low-pass filter
     */
    public SwerveTranslationInputProcessor(
            CommandGamepad controller,
            double deadband,
            double power,
            LinearVelocity maxVelocity,
            LinearAcceleration maxAcceleration,
            Time lowPassTimeConstant) {
        this(
                controller,
                deadband,
                power,
                maxVelocity.in(MetersPerSecond),
                maxAcceleration.in(MetersPerSecondPerSecond),
                lowPassTimeConstant.in(Seconds));
    }

    /**
     * Constructs a default SwerveTranslationInputProcessor based on {@link
     * com.stuypulse.robot.constants.DriverConstants} settings.
     *
     * @param controller The controller to read input from
     * @return A SwerveTranslationInputProcessor with default settings
     */
    public static SwerveTranslationInputProcessor getDefaultProcessor(CommandGamepad controller) {
        return new SwerveTranslationInputProcessor(
                controller,
                DriverConstants.Driver.Translation.DEADBAND,
                DriverConstants.Driver.Translation.POWER,
                DriverConstants.DriveConstraints.MAX_VELOCITY,
                DriverConstants.DriveConstraints.MAX_ACCEL,
                DriverConstants.Driver.Translation.LOW_PASS_TIME_CONSTANT);
    }

    /**
     * Read the raw joystick axes and store them as a velocity vector in {@link #processedSpeed}
     *
     * @return This instance of the class
     */
    private SwerveTranslationInputProcessor getDriverInputAsVelocity() {
        this.processedSpeed = new Translation2d(-controller.getLeftY(), -controller.getLeftX());
        return this;
    }

    /**
     * Apply a deadband on the X and Y axes to the current {@link #processedSpeed} vector using
     * {@link MathUtil#applyDeadband}
     *
     * @return This instance of the class
     */
    private SwerveTranslationInputProcessor applyDeadband() {
        double deadbandX = MathUtil.applyDeadband(this.processedSpeed.getX(), deadband);
        double deadbandY = MathUtil.applyDeadband(this.processedSpeed.getY(), deadband);
        this.processedSpeed = new Translation2d(deadbandX, deadbandY);
        return this;
    }

    /**
     * Limits the magnitude of the current {@link #processedSpeed} vector to 1
     *
     * @return This instance of the class
     */
    private SwerveTranslationInputProcessor applyLimitMagnitudeToOne() {
        double magnitude = this.processedSpeed.getNorm();

        if (magnitude > 1.0) {
            this.processedSpeed = this.processedSpeed.div(magnitude);
        }

        return this;
    }

    /**
     * Apply a power curve to the current {@link #processedSpeed} vector. The vector's magnitude is
     * raised according to the configured power while preserving direction.
     *
     * @return This instance of the class
     */
    private SwerveTranslationInputProcessor applyPowerCurve() {
        this.processedSpeed =
                this.processedSpeed.times(Math.pow(this.processedSpeed.getNorm(), power - 1));
        return this;
    }

    /**
     * Scale the {@link #processedSpeed} vector to the robot's maximum velocity. Multiplies the
     * current vector by maxVelocity (m/s).
     *
     * @return This instance of the class
     */
    private SwerveTranslationInputProcessor applyScalingToMaxVelocity() {
        this.processedSpeed = this.processedSpeed.times(maxVelocityMetersPerSecond);
        return this;
    }

    /**
     * Applies a rate limit to {@link #processedSpeed} using a {@link SlewRateLimiter} for each
     * axis. This limits the rate of change of the velocity vector to the max acceleration (m/s^2).
     *
     * @return This instance of the class
     */
    private SwerveTranslationInputProcessor applyRateLimit() {
        double limitedX = xRateLimiter.calculate(this.processedSpeed.getX());
        double limitedY = yRateLimiter.calculate(this.processedSpeed.getY());
        this.processedSpeed = new Translation2d(limitedX, limitedY);
        return this;
    }

    /**
     * Applies a low pass filter to {@link #processedSpeed} using a {@link LinearFilter} for each
     * axis. This smooths out the velocity vector and reduces noise.
     *
     * @return This instance of the class
     */
    private SwerveTranslationInputProcessor applyLowPassFilter() {
        double filteredX = xLowPassFilter.calculate(this.processedSpeed.getX());
        double filteredY = yLowPassFilter.calculate(this.processedSpeed.getY());
        this.processedSpeed = new Translation2d(filteredX, filteredY);
        return this;
    }

    /**
     * Update method that processes all filters and updates the filtered speed. This should be
     * called once per scheduler cycle in the Command using this processor, before retrieving the
     * processed velocity vector via {@link #get()}.
     */
    public void update() {
        getDriverInputAsVelocity()
                .applyDeadband()
                .applyPowerCurve()
                .applyLimitMagnitudeToOne()
                .applyScalingToMaxVelocity()
                .applyRateLimit()
                .applyLowPassFilter();
    }

    /**
     * Gets the processed linear velocity vector.
     *
     * @return The processed linear velocity vector
     */
    public Translation2d get() {
        return processedSpeed;
    }
}
