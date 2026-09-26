package cz.ok1job.cvut.dsva.utils.network;

import cz.ok1job.cvut.dsva.worker.*;
import cz.ok1job.cvut.dsva.utils.*;
import cz.ok1job.cvut.dsva.utils.enums.WorkerType;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import cz.ok1job.cvut.dsva.utils.LOG;

public interface INetwork {
    int ID_SIZE = 4;
    int CONTROL_SIZE = 1;
    int HEADER_SIZE = ID_SIZE + CONTROL_SIZE;
    int LENGTH_SIZE_BITS = 4;
    int ROLE_BITS = 2;
    int ROLE_MASK = (1 << ROLE_BITS) - 1;
    int ROLE_SHIFT = 6;
    int LENGTH_SIZE_SHIFT = 2;
    int LENGTH_SIZE_MASK = ((1 << LENGTH_SIZE_BITS) - 1) << LENGTH_SIZE_SHIFT;
    int MAX_LENGTH_SIZE = (1 << LENGTH_SIZE_BITS) - 1;

    default String printPacket(byte[] packet) {
        if (packet.length < HEADER_SIZE) {
            throw new IllegalArgumentException("Packet is shorter than its header");
        }

        int control = packet[ID_SIZE] & 0xFF;
        int lengthSize = (control & LENGTH_SIZE_MASK) >>> LENGTH_SIZE_SHIFT;
        int roleValue = (control >>> ROLE_SHIFT) & ROLE_MASK;
        int dataLength = readLength(packet, lengthSize);
        int dataOffset = HEADER_SIZE + lengthSize;
        if (packet.length != dataOffset + dataLength) {
            throw new IllegalArgumentException("Packet length does not match its length field");
        }

        return Utils.toBinary(Arrays.copyOfRange(packet, 0, ID_SIZE)) + " "
                + toBits(roleValue, ROLE_BITS) + " "
                + toBits(lengthSize, LENGTH_SIZE_BITS)
                + (lengthSize == 0 ? ""
                        : " " + Utils.toBinary(
                                Arrays.copyOfRange(packet, HEADER_SIZE, dataOffset)))
                + (dataLength == 0 ? ""
                        : " " + Utils.toBinary(
                                Arrays.copyOfRange(packet, dataOffset, packet.length)));
    }

    static String toBits(int value, int width) {
        return String.format("%" + width + "s", Integer.toBinaryString(value))
                .replace(' ', '0');
    }

    default public byte[] send(byte[] data) {
        Worker worker = (Worker) this;
        byte[] packet = encode(worker, data);
        LOG.info("Sending data from " + worker.getType() + " with ID " + worker.id() + ": \"" + new String(data)
                + "\"");
        LOG.info("Sent data:\t\"" + printPacket(packet) + "\"");
        return packet;
    }

    default public byte[] receive(byte[] packet) {
        byte[] data = decode(packet);
        LOG.info("Received data:\t\"" + printPacket(packet) + "\"");
        return data;
    }

    default public byte[] encode(Worker worker, byte[] data) {
        int lengthSize = lengthSize(data.length);
        int packetHeaderSize = HEADER_SIZE + lengthSize;
        byte[] packet = new byte[packetHeaderSize + data.length];

        byte[] id = worker.id().value().getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(id, 0, packet, 0, ID_SIZE);

        packet[ID_SIZE] = (byte) ((worker.getType().value() << ROLE_SHIFT)
                | (lengthSize << LENGTH_SIZE_SHIFT));
        for (int index = 0; index < lengthSize; index++) {
            packet[HEADER_SIZE + index] = (byte) (data.length >>> (8 * (lengthSize - index - 1)));
        }
        System.arraycopy(data, 0, packet, packetHeaderSize, data.length);

        return packet;
    }

    default public byte[] decode(byte[] packet) {
        if (packet.length < HEADER_SIZE) {
            throw new IllegalArgumentException("Packet is shorter than its header");
        }

        int control = packet[ID_SIZE] & 0xFF;
        int lengthSize = (control & LENGTH_SIZE_MASK) >>> LENGTH_SIZE_SHIFT;
        int dataLength = readLength(packet, lengthSize);
        int dataOffset = HEADER_SIZE + lengthSize;
        if (packet.length != dataOffset + dataLength) {
            throw new IllegalArgumentException("Packet length does not match its length field");
        }

        String id = new String(packet, 0, ID_SIZE, StandardCharsets.US_ASCII);
        int roleValue = (control >>> ROLE_SHIFT) & ROLE_MASK;
        WorkerType type = WorkerType.values()[roleValue];
        byte[] data = Arrays.copyOfRange(packet, dataOffset, packet.length);

        LOG.info("Decoded packet ID: " + id + ", length: " + dataLength + ", role: " + type + ", data: \""
                + new String(data) + "\"");
        return data;
    }

    static int lengthSize(int dataLength) {
        int size = 0;
        int remaining = dataLength;
        while (remaining != 0) {
            size++;
            remaining >>>= 8;
        }
        if (size > MAX_LENGTH_SIZE) {
            throw new IllegalArgumentException("Data is too long for the packet length field");
        }
        return size;
    }

    static int readLength(byte[] packet, int lengthSize) {
        if (lengthSize > MAX_LENGTH_SIZE || packet.length < HEADER_SIZE + lengthSize) {
            throw new IllegalArgumentException("Invalid packet length field");
        }

        int dataLength = 0;
        for (int index = 0; index < lengthSize; index++) {
            dataLength = (dataLength << 8) | (packet[HEADER_SIZE + index] & 0xFF);
        }
        return dataLength;
    }
}
