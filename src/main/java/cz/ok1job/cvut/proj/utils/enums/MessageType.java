package cz.ok1job.cvut.proj.utils.enums;

public enum MessageType {
    NODE(0b00),
    CONTROL(0b01),
    SLAVE(0b10),
    MASTER(0b11);

    private final int value;

    MessageType(int value) {
        this.value = value;
    }

    public int value() {
        return value;
    }
}
