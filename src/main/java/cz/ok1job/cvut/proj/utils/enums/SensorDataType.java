package cz.ok1job.cvut.proj.utils.enums;

public enum SensorDataType {

    WIFI(0),
    BT(1),
    RSSI(2),
    TOA(3),
    DOA(4),
    SDR(5);

    private final int value;

    SensorDataType(int value) {
        this.value = value;
    }

    public int value() {
        return value;
    }
}
