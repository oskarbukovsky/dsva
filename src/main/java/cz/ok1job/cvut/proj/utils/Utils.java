package cz.ok1job.cvut.proj.utils;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Utils {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<SensorId, IBeaconIdentity> IBEACON_IDENTITIES = new ConcurrentHashMap<>();
        private static final Map<SensorId, WifiNetwork> WIFI_NETWORKS = new ConcurrentHashMap<>();

        private record WifiNetwork(String ssid, String bssid, int channel, String security) {
        }

        private static final String[] WIFI_SSIDS = {
            "CVUT-Guest", "Home-WiFi", "Office-Network", "Cafe_Free_WiFi", "IoT-Lab"
        };
        private static final int[] WIFI_CHANNELS = { 1, 6, 11, 36, 40, 44, 48, 149, 153, 157, 161 };
        private static final String[] WIFI_SECURITY = {
            "WPA2-Personal", "WPA3-Personal", "WPA2/WPA3-Personal", "Open"
        };

    private record IBeaconIdentity(byte[] uuid, int major, int minor, byte measuredPower, int companyId) {
    }

    private record Manufacturer(int id, String name) {
    }

    private static final Manufacturer[] MANUFACTURERS = {
            new Manufacturer(0x004C, "Apple, Inc."),
            new Manufacturer(0x0006, "Microsoft"),
            new Manufacturer(0x0002, "Intel Corp."),
            new Manufacturer(0x000C, "Ericsson Technology Licensing"),
            new Manufacturer(0x000D, "Texas Instruments Inc."),
            new Manufacturer(0x0059, "Nordic Semiconductor ASA"),
            new Manufacturer(0x0075, "Samsung Electronics Co. Ltd."),
            new Manufacturer(0x00E0, "Google"),
            new Manufacturer(0x02E5, "Espressif Systems (Shanghai) Co. Ltd."),
            new Manufacturer(0x038F, "Xiaomi Communications Co. Ltd.")
    };

    private static final byte[] IBEACON_UUID = {
            (byte) 0xE2, (byte) 0xC5, (byte) 0x6D, (byte) 0xB5,
            (byte) 0xDF, (byte) 0xFB, (byte) 0x48, (byte) 0xD2,
            (byte) 0xB0, (byte) 0x60, (byte) 0xD0, (byte) 0xF5,
            (byte) 0xA7, (byte) 0x10, (byte) 0x96, (byte) 0xE0
    };

    public static byte[] generateIBeaconData(SensorId sensorId) {
        if (sensorId == null) {
            throw new IllegalArgumentException("sensorId");
        }

        IBeaconIdentity identity = IBEACON_IDENTITIES.computeIfAbsent(sensorId, key -> {
            byte[] uuid = new byte[16];
            RANDOM.nextBytes(uuid);
            uuid[6] = (byte) ((uuid[6] & 0x0F) | 0x40);
            uuid[8] = (byte) ((uuid[8] & 0x3F) | 0x80);
            int major = RANDOM.nextInt(1, 0x10000);
            int minor = RANDOM.nextInt(1, 0x10000);
            byte measuredPower = (byte) RANDOM.nextInt(-64, -55);
            int companyId = MANUFACTURERS[RANDOM.nextInt(MANUFACTURERS.length)].id();
            return new IBeaconIdentity(uuid, major, minor, measuredPower, companyId);
        });

        return generateIBeaconData(identity);
    }

    public static byte[] generateWifiBeaconData(SensorId sensorId) {
        if (sensorId == null) {
            throw new IllegalArgumentException("sensorId");
        }

        WifiNetwork network = WIFI_NETWORKS.computeIfAbsent(sensorId, key -> {
            byte[] mac = new byte[6];
            RANDOM.nextBytes(mac);
            mac[0] = (byte) ((mac[0] & 0xFC) | 0x02);
            String bssid = String.format("%02X:%02X:%02X:%02X:%02X:%02X",
                    mac[0] & 0xFF, mac[1] & 0xFF, mac[2] & 0xFF,
                    mac[3] & 0xFF, mac[4] & 0xFF, mac[5] & 0xFF);
            return new WifiNetwork(
                    WIFI_SSIDS[RANDOM.nextInt(WIFI_SSIDS.length)],
                    bssid,
                    WIFI_CHANNELS[RANDOM.nextInt(WIFI_CHANNELS.length)],
                    WIFI_SECURITY[RANDOM.nextInt(WIFI_SECURITY.length)]);
        });

        int frequencyMhz = network.channel() <= 14
                ? 2407 + network.channel() * 5
                : 5000 + network.channel() * 5;
        int rssiDbm = RANDOM.nextInt(-85, -34);
        String payload = "WIFI|SSID=" + network.ssid()
                + "|BSSID=" + network.bssid()
                + "|CHANNEL=" + network.channel()
                + "|FREQUENCY_MHZ=" + frequencyMhz
                + "|RSSI_DBM=" + rssiDbm
                + "|SECURITY=" + network.security()
                + "|HIDDEN=false";
        return payload.getBytes(StandardCharsets.UTF_8);
    }

    public static String decodeWifiBeaconData(byte[] data) {
        if (data == null) {
            throw new IllegalArgumentException("Wi-Fi beacon data must not be null");
        }

        String payload = new String(data, StandardCharsets.UTF_8);
        String[] parts = payload.split("\\|");
        if (parts.length != 8 || !parts[0].equals("WIFI")) {
            throw new IllegalArgumentException("Data does not contain a valid Wi-Fi beacon payload");
        }

        Map<String, String> fields = new java.util.HashMap<>();
        for (int index = 1; index < parts.length; index++) {
            int separator = parts[index].indexOf('=');
            if (separator <= 0) {
                throw new IllegalArgumentException("Invalid Wi-Fi beacon field: " + parts[index]);
            }
            fields.put(parts[index].substring(0, separator), parts[index].substring(separator + 1));
        }

        try {
            int channel = Integer.parseInt(fields.get("CHANNEL"));
            int frequencyMhz = Integer.parseInt(fields.get("FREQUENCY_MHZ"));
            int rssiDbm = Integer.parseInt(fields.get("RSSI_DBM"));
            String ssid = fields.get("SSID");
            String bssid = fields.get("BSSID");
            String security = fields.get("SECURITY");
            String hidden = fields.get("HIDDEN");
            if (ssid == null || bssid == null || security == null || hidden == null) {
                throw new IllegalArgumentException("Wi-Fi beacon is missing required fields");
            }

            return "Wi-Fi network"
                    + " | SSID=" + ssid
                    + " | BSSID=" + bssid
                    + " | Channel=" + channel
                    + " | Frequency=" + frequencyMhz + " MHz"
                    + " | Signal=" + rssiDbm + " dBm RSSI"
                    + " | Security=" + security
                    + " | Hidden=" + hidden;
        } catch (NumberFormatException | NullPointerException exception) {
            throw new IllegalArgumentException("Invalid Wi-Fi beacon field value", exception);
        }
    }

    private static byte[] generateIBeaconData(IBeaconIdentity identity) {
        ByteBuffer packet = ByteBuffer.allocate(30);
        packet.put((byte) 0x02);
        packet.put((byte) 0x01);
        packet.put((byte) 0x06);
        packet.put((byte) 0x1A);
        packet.put((byte) 0xFF);
        packet.put((byte) (identity.companyId() & 0xFF));
        packet.put((byte) ((identity.companyId() >>> 8) & 0xFF));
        packet.put((byte) 0x02);
        packet.put((byte) 0x15);
        packet.put(identity.uuid());
        packet.putShort((short) identity.major());
        packet.putShort((short) identity.minor());
        packet.put(identity.measuredPower());

        return packet.array();
    }

    public static byte[] generateIBeaconData(int minor) {
        if (minor < 0 || minor > 0xFFFF) {
            throw new IllegalArgumentException("Minor must fit in two bytes");
        }

        ByteBuffer packet = ByteBuffer.allocate(30);
        packet.put((byte) 0x02);
        packet.put((byte) 0x01);
        packet.put((byte) 0x06);
        packet.put((byte) 0x1A);
        packet.put((byte) 0xFF);
        packet.put((byte) 0x4C);
        packet.put((byte) 0x00);
        packet.put((byte) 0x02);
        packet.put((byte) 0x15);
        packet.put(IBEACON_UUID);
        packet.putShort((short) 1);
        packet.putShort((short) minor);
        packet.put((byte) 0xC5);

        return packet.array();
    }

    public static String decodeIBeaconData(byte[] data) {
        if (data == null) {
            throw new IllegalArgumentException("Beacon data must not be null");
        }
        if (data.length != 30
                || (data[0] & 0xFF) != 0x02
                || (data[1] & 0xFF) != 0x01
                || (data[3] & 0xFF) != 0x1A
                || (data[4] & 0xFF) != 0xFF
                || (data[7] & 0xFF) != 0x02
                || (data[8] & 0xFF) != 0x15) {
            throw new IllegalArgumentException("Data does not contain a valid iBeacon payload");
        }

        String uuid = String.format("%02X%02X%02X%02X-%02X%02X-%02X%02X-%02X%02X-%02X%02X%02X%02X%02X%02X",
                data[9] & 0xFF, data[10] & 0xFF, data[11] & 0xFF, data[12] & 0xFF,
                data[13] & 0xFF, data[14] & 0xFF, data[15] & 0xFF, data[16] & 0xFF,
                data[17] & 0xFF, data[18] & 0xFF, data[19] & 0xFF, data[20] & 0xFF,
                data[21] & 0xFF, data[22] & 0xFF, data[23] & 0xFF, data[24] & 0xFF);
        int major = ((data[25] & 0xFF) << 8) | (data[26] & 0xFF);
        int minor = ((data[27] & 0xFF) << 8) | (data[28] & 0xFF);
        int measuredPower = data[29];
        int companyId = (data[5] & 0xFF) | ((data[6] & 0xFF) << 8);
        String manufacturer = getManufacturerName(companyId);

        return "BT iBeacon"
                + " | Length 1=0x" + String.format("%02X", data[0] & 0xFF)
                + " | AD Type 1=0x" + String.format("%02X", data[1] & 0xFF) + " (Flags)"
                + " | Flags=0x" + String.format("%02X", data[2] & 0xFF)
                + " | Length 2=0x" + String.format("%02X", data[3] & 0xFF)
                + " | AD Type 2=0x" + String.format("%02X", data[4] & 0xFF) + " (Manufacturer Specific)"
                + " | Company=" + manufacturer + " (0x" + String.format("%04X", companyId) + ")"
                + " | Beacon Type=0x" + String.format("%02X", data[7] & 0xFF) + " (iBeacon)"
                + " | Data Length=0x" + String.format("%02X", data[8] & 0xFF) + " (21 bytes)"
                + " | UUID=" + uuid
                + " | Major=" + major
                + " | Minor=" + minor
                + " | Measured Power=" + measuredPower + " dBm (0x"
                + String.format("%02X", data[29] & 0xFF) + ")";
    }

    private static String getManufacturerName(int companyId) {
        for (Manufacturer manufacturer : MANUFACTURERS) {
            if (manufacturer.id() == companyId) {
                return manufacturer.name();
            }
        }
        return "Neznámý výrobce";
    }

    public static String toHex(byte[] data) {
        StringBuilder result = new StringBuilder(data.length * 3);
        for (byte value : data) {
            if (!result.isEmpty()) {
                result.append(' ');
            }
            result.append(String.format("%02X", value & 0xFF));
        }
        return result.toString();
    }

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

    public static void CloseApp() {
        LOG.debug("App is closing...");
        Thread[] threads = new Thread[Thread.activeCount()];
        Thread.enumerate(threads);
        for (Thread thread : threads) {
            if (thread != null && thread.isAlive() && !thread.getName().equals("MainThread")) {
                thread.interrupt();
                LOG.debug("Interrupted thread: " + thread.getName());
            }
        }
    }
}
