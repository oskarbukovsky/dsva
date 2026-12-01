package cz.ok1job.cvut.proj.utils.enums;

public enum SensorType {
    NODE(0b00),
    CONTROL(0b01),
    SLAVE(0b10),
    MASTER(0b11);

    private final int value;

    SensorType(int value) {
        this.value = value;
    }

    public int value() {
        return value;
    }

    public boolean is(SensorType type) {
        return switch (type) {
            case NODE -> this == NODE;
            case CONTROL -> this == CONTROL || this == MASTER || this == SLAVE;
            case MASTER -> this == MASTER;
            case SLAVE -> this == SLAVE;
        };
    }
}