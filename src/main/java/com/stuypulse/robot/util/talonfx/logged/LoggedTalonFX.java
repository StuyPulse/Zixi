/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.talonfx.logged;

import org.wpilib.tunable.Tunables;
import org.wpilib.units.measure.*;
import org.wpilib.util.Alert;

import com.ctre.phoenix6.BaseStatusSignal;
import com.ctre.phoenix6.CANBus;
import com.ctre.phoenix6.StatusSignal;
import com.ctre.phoenix6.configs.SlotConfigs;
import com.ctre.phoenix6.hardware.TalonFX;

import java.util.ArrayList;
import java.util.List;

/**
 * A {@link TalonFX} motor controller with built-in signal logging for AdvantageKit.
 *
 * <p>This class wraps the commonly used TalonFX status signals and provides a convenient method for
 * refreshing those signals and copying their values into a {@link TalonFXInputs} object.
 *
 * <h2>Usage</h2>
 *
 * <p>Include a {@link TalonFXInputs} field for each motor that should have its telemetry logged.
 *
 * <pre>{@code
 * @AutoLog
 * class IntakeIOInputs {
 *     TalonFXInputs pivotInputs = new TalonFXInputs();
 *     TalonFXInputs rollerInputs = new TalonFXInputs();
 * }
 * }</pre>
 *
 * <h3>Creating the Motor</h3>
 *
 * <p>Use {@code LoggedTalonFX} anywhere a normal {@link TalonFX} would be used:
 *
 * <pre>{@code
 * private final LoggedTalonFX pivotMotor;
 *
 * public IntakeIOReal() {
 *     pivotMotor = new LoggedTalonFX(
 *             IntakeDeviceIds.PIVOT,
 *             GlobalSettings.RIO);
 *
 *     // Use `withSignal` to log extra signals beyond the base six.
 *     pivotMotor
 *      .withSignal(pivotMotor.getReverseLimit());
 * }
 * }</pre>
 *
 * <h3>Updating Inputs</h3>
 *
 * <p>Call {@link #updateInputs(TalonFXInputs)} from the subsystem's IO implementation to refresh
 * the motor telemetry:
 *
 * <pre>{@code
 * @Override
 * public void updateInputs(IntakeIOInputs inputs) {
 *     pivotMotor.updateInputs(inputs.pivotInputs);
 *     rollerMotor.updateInputs(inputs.rollerInputs);
 * }
 * }</pre>
 *
 * @see TalonFXInputs
 * @author Faizaan (https://github.com/Faizaan-J)
 */
public class LoggedTalonFX extends TalonFX {
    private final StatusSignal<Current> supplyCurrent;
    private final StatusSignal<Current> statorCurrent;
    private final StatusSignal<Temperature> temperature;
    private final StatusSignal<Angle> position;
    private final StatusSignal<Voltage> appliedVoltage;
    private final StatusSignal<AngularVelocity> velocity;

    private final List<StatusSignal<?>> additionalSignals = new ArrayList<>();
    // keep references of alerts to stop java from complaining about resource leak
    private final List<Alert> additionalSignalAlerts = new ArrayList<>();

    public LoggedTalonFX(int deviceId, CANBus bus) {
        super(deviceId, bus);
        supplyCurrent = getSupplyCurrent();
        statorCurrent = getStatorCurrent();
        temperature = getDeviceTemp();
        position = getPosition();
        appliedVoltage = getMotorVoltage();
        velocity = getVelocity();
    }

    public LoggedTalonFX(int deviceId) {
        this(deviceId, new CANBus());
    }

    /**
     * Adds a status signal to be logged and replayed.
     *
     * @param <T> The datatype the status signal stores
     * @param signal The status signal to log.
     * @return This instance of the class, for method chaining.
     */
    public <T> LoggedTalonFX withSignal(StatusSignal<T> signal) {
        if (!LogTableUtil.isSupportedType(signal.getValue())) {
            Alert alert =
                    new Alert(
                            "LoggedTalonFX #" + getDeviceID(),
                            "Unsupported signal type for logging: " + signal.getName(),
                            Alert.Level.MEDIUM);
            alert.set(true);
            additionalSignalAlerts.add(alert);

            return this;
        }

        additionalSignals.add(signal);
        return this;
    }

    /**
     * Refreshes the motor status signals and updates the provided inputs.
     *
     * @param inputs The inputs object to update.
     */
    public void updateInputs(TalonFXInputs inputs) {
        BaseStatusSignal.refreshAll(
                supplyCurrent, statorCurrent, temperature, position, appliedVoltage, velocity);

        if (!additionalSignals.isEmpty()) {
            for (StatusSignal<?> signal : additionalSignals) {
                signal.refresh();
                inputs.recordAdditionalSignal(signal.getName(), signal.getValue());
            }
        }

        inputs.connected = isConnected();
        inputs.supplyCurrent = supplyCurrent.getValue();
        inputs.statorCurrent = statorCurrent.getValue();
        inputs.temperature = temperature.getValue();
        inputs.position = position.getValue();
        inputs.appliedVoltage = appliedVoltage.getValue();
        inputs.velocity = velocity.getValue();
    }

    private boolean hasTunablePID = false;

    /**
     * Publishes tunables for each PID constant.
     * @param name Name of the motor.
     * @param slotNumber Gains slot to make tunable.
     * @return This instance of the class, for method chaining.
     */
    public LoggedTalonFX withTunablePID(String name, int slotNumber) {
        if (hasTunablePID) {
            return this;
        }
        SlotConfigs config = new SlotConfigs();
        config.SlotNumber = slotNumber;
        Tunables.publishDouble(name + "/kP", () -> config.kP, kP -> {
            config.withKD(kP);
            this.getConfigurator().apply(config);
        });
        Tunables.publishDouble(name + "/kI", () -> config.kI, kI -> {
            config.withKD(kI);
            this.getConfigurator().apply(config);
        });
        Tunables.publishDouble(name + "/kD", () -> config.kD, kD -> {
            config.withKD(kD);
            this.getConfigurator().apply(config);
        });
        hasTunablePID = true;
        return this;
    }
}
