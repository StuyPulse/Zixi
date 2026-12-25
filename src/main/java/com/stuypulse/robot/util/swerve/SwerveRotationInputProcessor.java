/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.swerve;

import static org.wpilib.units.Units.RadiansPerSecond;
import static org.wpilib.units.Units.Seconds;

import com.stuypulse.robot.constants.DriverConstants;
import com.stuypulse.robot.constants.GlobalSettings;

import org.wpilib.command3.button.CommandGamepad;
import org.wpilib.math.filter.LinearFilter;
import org.wpilib.math.util.MathUtil;
import org.wpilib.units.measure.AngularVelocity;
import org.wpilib.units.measure.Time;

/**
 * Processes driver joystick input into a filtered swerve angular velocity value.
 *
 * <p>This is intended to replace StuyLib's IStream and Filters and use pure WPILib and Java.
 *
 * <p>Each update processes the right joystick X axis in the following order:
 *
 * <ul>
 *   <li>Reads the right joystick X axis
 *   <li>Applies a deadband
 *   <li>Applies a signed power curve
 *   <li>Scales the input to the maximum angular velocity
 *   <li>Applies a low-pass filter
 * </ul>
 *
 * <p>Call {@link #update()} once per scheduler cycle, then use {@link #get()} to retrieve the
 * processed angular velocity.
 *
 * @author Faizaan (https://github.com/Faizaan-J)
 */
public class SwerveRotationInputProcessor {
    private final CommandGamepad controller;
    private final double deadband;
    private final double power;

    private final double maxAngularVelocityRadiansPerSecond;

    private final LinearFilter lowPassFilter;

    /** The processed angular velocity after the full processing and filtering. */
    private double processedAngularVelocity;

    /**
     * Constructs a new SwerveRotationInputProcessor with the specified parameters.
     *
     * @param controller The controller to read input from
     * @param deadband The deadband to apply to the input (0-1)
     * @param power The power to apply to the input
     * @param maxAngularVelocityRadiansPerSecond The maximum angular velocity, in radians per
     *     second, to scale the input
     * @param lowPassTimeConstantSeconds The time constant, in seconds, for the low pass filter
     */
    public SwerveRotationInputProcessor(
            CommandGamepad controller,
            double deadband,
            double power,
            double maxAngularVelocityRadiansPerSecond,
            double lowPassTimeConstantSeconds) {
        this.controller = controller;
        this.deadband = deadband;
        this.power = power;
        this.maxAngularVelocityRadiansPerSecond = maxAngularVelocityRadiansPerSecond;

        this.lowPassFilter =
                LinearFilter.singlePoleIIR(
                        lowPassTimeConstantSeconds, GlobalSettings.DT.in(Seconds));

        this.processedAngularVelocity = 0;
    }

    /**
     * Constructs a new SwerveRotationInputProcessor with the specified parameters.
     *
     * @param controller The controller to read input from
     * @param deadband The deadband to apply to the input (0-1)
     * @param power The power to apply to the input
     * @param maxAngularVelocity The maximum angular velocity to scale the input to
     * @param lowPassTimeConstant The time constant for the low-pass filter
     */
    public SwerveRotationInputProcessor(
            CommandGamepad controller,
            double deadband,
            double power,
            AngularVelocity maxAngularVelocity,
            Time lowPassTimeConstant) {
        this(
                controller,
                deadband,
                power,
                maxAngularVelocity.in(RadiansPerSecond),
                lowPassTimeConstant.in(Seconds));
    }

    /**
     * Constructs a default SwerveRotationInputProcessor based on {@link
     * com.stuypulse.robot.constants.DriverConstants} settings.
     *
     * @param controller The controller to read input from
     * @return A SwerveRotationInputProcessor with default settings
     */
    public static SwerveRotationInputProcessor getDefaultProcessor(CommandGamepad controller) {
        return new SwerveRotationInputProcessor(
                controller,
                DriverConstants.Driver.Rotation.DEADBAND,
                DriverConstants.Driver.Rotation.POWER,
                DriverConstants.DriveConstraints.MAX_ANGULAR_VEL,
                DriverConstants.Driver.Rotation.LOW_PASS_TIME_CONSTANT);
    }

    /**
     * Read the raw joystick axis value for the right X axis and store it in {@link
     * #processedAngularVelocity}
     *
     * @return This instance of the class
     */
    private SwerveRotationInputProcessor getRightX() {
        this.processedAngularVelocity = controller.getRightX();
        return this;
    }

    /**
     * Applies a deadband to the current {@link #processedAngularVelocity} value.
     *
     * @return This instance of the class
     */
    private SwerveRotationInputProcessor applyDeadband() {
        this.processedAngularVelocity =
                MathUtil.applyDeadband(this.processedAngularVelocity, deadband);
        return this;
    }

    /**
     * Apply a power curve to the current {@link #processedAngularVelocity} value.
     *
     * @return This instance of the class
     */
    private SwerveRotationInputProcessor applyPowerCurve() {
        this.processedAngularVelocity =
                Math.pow(Math.abs(this.processedAngularVelocity), power)
                        * Math.signum(this.processedAngularVelocity);
        return this;
    }

    /**
     * Scale the {@link #processedAngularVelocity} value to the robot's maximum velocity.
     *
     * @return This instance of the class
     */
    private SwerveRotationInputProcessor applyScalingToMaxAngularVelocity() {
        this.processedAngularVelocity =
                this.processedAngularVelocity * maxAngularVelocityRadiansPerSecond;
        return this;
    }

    /**
     * Applies a low pass filter to {@link #processedAngularVelocity} using a {@link LinearFilter}.
     * This smooths out the input and reduces noise.
     *
     * @return This instance of the class
     */
    private SwerveRotationInputProcessor applyLowPassFilter() {
        this.processedAngularVelocity = lowPassFilter.calculate(this.processedAngularVelocity);
        return this;
    }

    /**
     * Update method that processes all filters and updates the filtered angular velocity. This
     * should be called once per scheduler cycle in the Command using this processor, before
     * retrieving the processed angular velocity via {@link #get()}.
     */
    public void update() {
        getRightX()
                .applyDeadband()
                .applyPowerCurve()
                .applyScalingToMaxAngularVelocity()
                .applyLowPassFilter();
    }

    /**
     * Gets the processed angular velocity.
     *
     * @return The processed angular velocity
     */
    public AngularVelocity get() {
        return RadiansPerSecond.of(processedAngularVelocity);
    }
}
