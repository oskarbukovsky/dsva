package cz.ok1job.cvut.dsva.utils;

public class Utils {
    public static String toBinary(byte[] data) {
        return toBinary(data, data.length);
    }

    public static String toBinary(byte[] data, int... separators) {
        StringBuilder result = new StringBuilder();

        for (int index = 0; index < data.length; index++) {
            for (int separator : separators) {
                if (index == separator) {
                    result.append(' ');
                    break;
                }
            }

            byte value = data[index];
            result.append(String.format("%8s", Integer.toBinaryString(value & 0xFF))
                    .replace(' ', '0'));
        }

        return result.toString();
    }
}
