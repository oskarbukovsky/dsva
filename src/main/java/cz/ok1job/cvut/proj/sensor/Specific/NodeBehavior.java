package cz.ok1job.cvut.proj.sensor.Specific;

import cz.ok1job.cvut.proj.utils.*;
import cz.ok1job.cvut.proj.sensor.Sensor;
import cz.ok1job.cvut.proj.utils.enums.SensorType;

public class NodeBehavior {
    protected final Sensor sensor;

    public NodeBehavior(Sensor sensor) {
        this.sensor = sensor;
    }

    public SensorType getType() {
        return sensor.getType();
    }

    public SensorId getId() {
        return sensor.id();
    }

    public void changeType(SensorType newType) {
        sensor.transformRole(newType);
    }

}