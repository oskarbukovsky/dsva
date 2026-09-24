package cz.ok1job.cvut.dsva.utils.enums;

public enum Type {
    NODE(0b00),
    CONTROL(0b01),
    SLAVE(0b10),
    MASTER(0b11);

    private final int value;

    Type(int value) {
        this.value = value;
    }

    public int value() {
        return value;
    }

    public boolean is(Type type) {
        return switch (type) {
            case NODE -> this == NODE;
            case CONTROL -> this == CONTROL || this == MASTER || this == SLAVE;
            case MASTER -> this == MASTER;
            case SLAVE -> this == SLAVE;
        };
    }
}