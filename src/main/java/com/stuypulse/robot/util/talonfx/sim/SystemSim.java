/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.talonfx.sim;

import static org.wpilib.units.Units.*;

import org.wpilib.simulation.DCMotorSim;
import org.wpilib.simulation.ElevatorSim;
import org.wpilib.simulation.FlywheelSim;
import org.wpilib.simulation.SingleJointedArmSim;
import org.wpilib.units.measure.*;

/**
 * A common interface for WPILib linear system simulations.
 *
 * <p>This interface defines the contract for a system simulation, which is used to abstract the
 * behavior of all WPILib linear system sims in one interface.
 *
 * @param <T> The wrapped WPILib simulation type
 */
public interface SystemSim<T> {
    /**
     * Sets the input voltage, in volts, for the simulation.
     *
     * @param volts The input voltage, in volts, to set for the simulation.
     */
    void setInputVoltage(double volts);

    /**
     * Sets the input voltage for the simulation.
     *
     * @param voltage The input voltage to set for the simulation
     */
    default void setInputVoltage(Voltage voltage) {
        setInputVoltage(voltage.in(Volts));
    }

    /**
     * Updates the simulation
     *
     * @param dtSeconds The time step, in seconds, to advance the simulation
     */
    void update(double dtSeconds);

    /**
     * Updates the simulation
     *
     * @param dt The time step to advance the simulation
     */
    default void update(Time dt) {
        update(dt.in(Seconds));
    }

    /**
     * Gets the current position of the mechanism in the simulation.
     *
     * @return The current position of the mechanism.
     */
    Angle getMechanismPosition();

    /**
     * Gets the current position, in radians, of the mechanism in the simulation.
     *
     * @return The current position, in radians, of the mechanism
     */
    default double getMechanismPositionRadians() {
        return getMechanismPosition().in(Radians);
    }

    /**
     * Gets the current velocity of the mechanism in the simulation.
     *
     * @return The current velocity of the mechanism
     */
    AngularVelocity getMechanismVelocity();

    /**
     * Gets the current velocity, in radians per second, of the mechanism in the simulation.
     *
     * @return The current velocity, in radans per second, of the mechanism
     */
    default double getMechanismVelocityRadiansPerSecond() {
        return getMechanismVelocity().in(RadiansPerSecond);
    }

    /**
     * Gets the wrapped WPILib linear system simulation instance.
     *
     * @return The wrapped WPILib linear system simulation instance.
     */
    T getLinearSystemSim();

    /**
     * Constructs a {@link SystemSim} wrapper around a {@link DCMotorSim}.
     *
     * @param dcMotorSim The {@link DCMotorSim} to wrap
     * @return A {@link SystemSim} wrapping the provided {@link DCMotorSim}
     */
    static SystemSim<DCMotorSim> of(DCMotorSim dcMotorSim) {
        return new SystemSim<DCMotorSim>() {
            /** {@inheritDoc} */
            @Override
            public void setInputVoltage(double volts) {
                dcMotorSim.setInputVoltage(volts);
            }

            /** {@inheritDoc} */
            @Override
            public void update(double dtSeconds) {
                dcMotorSim.update(dtSeconds);
            }

            /** {@inheritDoc} */
            @Override
            public Angle getMechanismPosition() {
                return Radians.of(dcMotorSim.getAngularPosition());
            }

            /** {@inheritDoc} */
            @Override
            public AngularVelocity getMechanismVelocity() {
                return RadiansPerSecond.of(dcMotorSim.getAngularVelocity());
            }

            /** {@inheritDoc} */
            @Override
            public DCMotorSim getLinearSystemSim() {
                return dcMotorSim;
            }
        };
    }

    /**
     * Creates a {@link SystemSim} wrapper around a {@link FlywheelSim}.
     *
     * <p>Since {@link FlywheelSim} does not track angular position, this wrapper maintains its own
     * position by adding the flywheel's angular velocity over each timestep.
     *
     * @param flywheelSim The {@link FlywheelSim} to wrap
     * @return A {@link SystemSim} wrapping the provided {@link FlywheelSim}
     */
    static SystemSim<FlywheelSim> of(FlywheelSim flywheelSim) {
        return new SystemSim<FlywheelSim>() {
            private Angle position = Rotations.zero();

            /** {@inheritDoc} */
            @Override
            public void setInputVoltage(double volts) {
                flywheelSim.setInputVoltage(volts);
            }

            /** {@inheritDoc} */
            @Override
            public void update(double dtSeconds) {
                flywheelSim.update(dtSeconds);
                position =
                        position.plus(
                                RadiansPerSecond.of(flywheelSim.getAngularVelocity())
                                        .times(Seconds.of(dtSeconds)));
            }

            /** {@inheritDoc} */
            @Override
            public Angle getMechanismPosition() {
                return position;
            }

            /** {@inheritDoc} */
            @Override
            public AngularVelocity getMechanismVelocity() {
                return RadiansPerSecond.of(flywheelSim.getAngularVelocity());
            }

            /** {@inheritDoc} */
            @Override
            public FlywheelSim getLinearSystemSim() {
                return flywheelSim;
            }
        };
    }

    /**
     * Constructs a {@link SystemSim} wrapper around a {@link SingleJointedArmSim}.
     *
     * @param armSim The {@link SingleJointedArmSim} to wrap
     * @return A {@link SystemSim} wrapping the provided {@link SingleJointedArmSim}
     */
    static SystemSim<SingleJointedArmSim> of(SingleJointedArmSim armSim) {
        return new SystemSim<SingleJointedArmSim>() {
            /** {@inheritDoc} */
            @Override
            public void setInputVoltage(double volts) {
                armSim.setInputVoltage(volts);
            }

            /** {@inheritDoc} */
            @Override
            public void update(double dtSeconds) {
                armSim.update(dtSeconds);
            }

            /** {@inheritDoc} */
            @Override
            public Angle getMechanismPosition() {
                return Radians.of(armSim.getAngle());
            }

            /** {@inheritDoc} */
            @Override
            public AngularVelocity getMechanismVelocity() {
                return RadiansPerSecond.of(armSim.getVelocity());
            }

            /** {@inheritDoc} */
            @Override
            public SingleJointedArmSim getLinearSystemSim() {
                return armSim;
            }
        };
    }

    /**
     * Constructs a {@link SystemSim} wrapper around a {@link ElevatorSim}.
     *
     * <p>Elevator position and velocity are converted from linear distance to angular measurement
     * using the provided drum radius, in meters.
     *
     * @param elevatorSim The {@link ElevatorSim} to wrap
     * @param drumRadiusMeters The radius, in meters, of the elevator drum
     * @return A {@link SystemSim} wrapping the provided {@link ElevatorSim}
     */
    static SystemSim<ElevatorSim> of(ElevatorSim elevatorSim, double drumRadiusMeters) {
        return new SystemSim<ElevatorSim>() {
            /** {@inheritDoc} */
            @Override
            public void setInputVoltage(double volts) {
                elevatorSim.setInputVoltage(volts);
            }

            /** {@inheritDoc} */
            @Override
            public void update(double dtSeconds) {
                elevatorSim.update(dtSeconds);
            }

            /** {@inheritDoc} */
            @Override
            public Angle getMechanismPosition() {
                return Radians.of(elevatorSim.getPosition() / drumRadiusMeters);
            }

            /** {@inheritDoc} */
            @Override
            public AngularVelocity getMechanismVelocity() {
                return RadiansPerSecond.of(elevatorSim.getVelocity() / drumRadiusMeters);
            }

            /** {@inheritDoc} */
            @Override
            public ElevatorSim getLinearSystemSim() {
                return elevatorSim;
            }
        };
    }

    /**
     * Constructs a {@link SystemSim} wrapper around a {@link ElevatorSim}.
     *
     * <p>Elevator position and velocity are converted from linear distance to angular measurement
     * using the provided drum radius.
     *
     * @param elevatorSim The {@link ElevatorSim} to wrap
     * @param drumRadius The radius of the elevator drum
     * @return A {@link SystemSim} wrapping the provided {@link ElevatorSim}
     */
    static SystemSim<ElevatorSim> of(ElevatorSim elevatorSim, Distance drumRadius) {
        return SystemSim.of(elevatorSim, drumRadius.in(Meters));
    }
}
