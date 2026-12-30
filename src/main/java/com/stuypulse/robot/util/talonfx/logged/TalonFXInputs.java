/************************ PROJECT ZIXI ************************/
/* Copyright (c) 2026 StuyPulse Robotics. All rights reserved.*/
/* This work is licensed under the terms of the MIT license.  */
/**************************************************************/
package com.stuypulse.robot.util.talonfx.logged;

import static org.wpilib.units.Units.*;

import org.wpilib.units.measure.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import org.littletonrobotics.junction.LogTable;
import org.littletonrobotics.junction.inputs.LoggableInputs;

/**
 * Contains logged data collected from a {@link LoggedTalonFX}.
 *
 * <p>A {@link TalonFXInputs} instance is typically stored as a field in a subsystem's {@code
 * IOInputs} class:
 *
 * <pre>{@code
 * @AutoLog
 * class IntakeIOInputs {
 *     TalonFXInputs pivotSignals = new TalonFXInputs();
 *     TalonFXInputs rollerSignals = new TalonFXInputs();
 * }
 * }</pre>
 *
 * <p>The values are populated by {@link LoggedTalonFX#updateInputs(TalonFXInputs)}.
 *
 * @see LoggedTalonFX
 * @see LogTableUtil
 * @author Faizaan (https://github.com/Faizaan-J)
 */
public class TalonFXInputs implements LoggableInputs, Cloneable {
    public boolean connected;
    public Current supplyCurrent;
    public Current statorCurrent;
    public Temperature temperature;
    public Angle position;
    public Voltage appliedVoltage;
    public AngularVelocity velocity;

    private Map<String, Object> additionalSignalValues;

    public TalonFXInputs() {
        connected = false;
        supplyCurrent = Amps.zero();
        statorCurrent = Amps.zero();
        temperature = Celsius.zero();
        position = Degrees.zero();
        appliedVoltage = Volts.zero();
        velocity = DegreesPerSecond.zero();
        additionalSignalValues = new HashMap<String, Object>();
    }

    /**
     * Records additional StatusSignals to be logged.
     *
     * @param name The name of the signal to log.
     * @param value The value of the signal to log.
     */
    void recordAdditionalSignal(String name, Object value) {
        this.additionalSignalValues.put(name, value);
    }

    /**
     * Returns the value of an additional logged StatusSignal, or null if signal is not logged.
     *
     * @param <T> The type of the signal value.
     * @param name The name of the StatusSignal to retrieve.
     * @param type The type of the signal value.
     * @return The value of the signal, or null if not logged.
     */
    public <T> T getAdditionalSignal(String name, Class<T> type) {
        Object value = additionalSignalValues.get(name);
        if (value == null) {
            return null;
        }

        return type.cast(value);
    }

    @Override
    public void toLog(LogTable table) {
        table.put("Connected", connected);
        table.put("SupplyCurrent", supplyCurrent);
        table.put("StatorCurrent", statorCurrent);
        table.put("Temperature", temperature);
        table.put("Position", position);
        table.put("AppliedVoltage", appliedVoltage);
        table.put("Velocity", velocity);

        for (Entry<String, Object> entry : additionalSignalValues.entrySet()) {
            LogTableUtil.put(table, entry.getKey(), entry.getValue());
        }
    }

    @Override
    public void fromLog(LogTable table) {
        connected = table.get("Connected", connected);
        supplyCurrent = table.get("SupplyCurrent", supplyCurrent);
        statorCurrent = table.get("StatorCurrent", statorCurrent);
        temperature = table.get("Temperature", temperature);
        position = table.get("Position", position);
        appliedVoltage = table.get("AppliedVoltage", appliedVoltage);
        velocity = table.get("Velocity", velocity);

        for (Entry<String, Object> entry : additionalSignalValues.entrySet()) {
            additionalSignalValues.put(
                    entry.getKey(), LogTableUtil.get(table, entry.getKey(), entry.getValue()));
        }
    }

    public TalonFXInputs clone() {
        TalonFXInputs copy = new TalonFXInputs();
        copy.connected = connected;
        copy.supplyCurrent = this.supplyCurrent;
        copy.statorCurrent = this.statorCurrent;
        copy.temperature = this.temperature;
        copy.position = this.position;
        copy.appliedVoltage = this.appliedVoltage;
        copy.velocity = this.velocity;
        copy.additionalSignalValues = new HashMap<>(this.additionalSignalValues);
        return copy;
    }
}
