package cz.ok1job.cvut.proj.sensor.Specific;

import cz.ok1job.cvut.proj.utils.*;
import cz.ok1job.cvut.proj.sensor.Sensor;

public class ControlBehavior extends NodeBehavior {
    public ControlBehavior(Sensor sensor) {
        super(sensor);
    }

    public void changeId(SensorId id) {
        sensor.changeId(id);
    }
}