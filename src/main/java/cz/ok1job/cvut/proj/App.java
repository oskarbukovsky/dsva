package cz.ok1job.cvut.proj;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

import cz.ok1job.cvut.proj.sensor.Sensor;
import cz.ok1job.cvut.proj.utils.LOG;
import cz.ok1job.cvut.proj.utils.Utils;
import cz.ok1job.cvut.proj.utils.enums.SensorType;
import cz.ok1job.cvut.proj.utils.network.TcpConnection;
import cz.ok1job.cvut.proj.utils.network.TcpEchoServer;

public class App extends Thread {
    private static final int SENSOR_COUNT = 10;
    private final ExecutorService sensorPool;

    public App() {
        AtomicInteger sensorNumber = new AtomicInteger(-1);
        ThreadFactory sensorFactory = runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("Sensor-" + sensorNumber.incrementAndGet());
            return thread;
        };
        this.sensorPool = Executors.newFixedThreadPool(SENSOR_COUNT, sensorFactory);
    }

    @Override
    public void start() {
        super.start();
        try {
            this.join();
        } catch (InterruptedException e) {
            LOG.error("App interrupted", e, true);
        }
    }

    @Override
    public void run() {
        Thread.currentThread().setName("App");
        LOG.info("App started");

        TcpEchoServer server = null;
        try {
            server = new TcpEchoServer(0);
            server.start();
            LOG.info("TCP server listening on port " + server.port());
            int serverPort = server.port();
            for (int index = 0; index < SENSOR_COUNT; index++) {
                sensorPool.execute(() -> {
                    try {
                        runSensor(serverPort);
                    } catch (Throwable exception) {
                        LOG.error(Thread.currentThread().getName() + " crashed", exception, true);
                    }
                });
            }
            while (!isInterrupted()) {
                LockSupport.parkNanos(1_000_000L);
            }
        } catch (IOException exception) {
            LOG.error("Cannot start TCP server", exception, true);
        } finally {
            sensorPool.shutdownNow();
            if (server != null) {
                try {
                    server.close();
                } catch (IOException exception) {
                    LOG.error("Cannot close TCP server", exception, true);
                }
            }
            try {
                sensorPool.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException exception) {
                interrupt();
            }
            LOG.info("App stopped");
        }
    }

    private void runSensor(int port) {
        Sensor sensor = new Sensor(SensorType.NODE);
        LOG.info(
                Thread.currentThread().getName() + " started with ID " + sensor.id() + " and type " + sensor.getType());

        long counter = 0;
        try (TcpConnection connection = TcpConnection.connect("127.0.0.1.nip.io", port)) {
            while (!Thread.currentThread().isInterrupted()) {
                counter++;
                // LOG.debug(Thread.currentThread().getName() + " tick: " + counter);
                byte[] beaconData = Utils.generateIBeaconData(sensor.id());
                // LOG.debug(Thread.currentThread().getName() + " iBeacon: " + Utils.toHex(beaconData));
                connection.send(sensor.send(beaconData));
                byte[] receivedData = sensor.receive(connection.receive());
                LOG.info(Thread.currentThread().getName() + " decoded: " + Utils.decodeIBeaconData(receivedData));

                byte[] wifiData = Utils.generateWifiBeaconData(sensor.id());
                connection.send(sensor.send(wifiData));
                byte[] receivedWifiData = sensor.receive(connection.receive());
                LOG.info(Thread.currentThread().getName() + " decoded: "
                    + Utils.decodeWifiBeaconData(receivedWifiData));
            }
        } catch (IOException exception) {
            if (!Thread.currentThread().isInterrupted()) {
                LOG.error("Worker network connection failed", exception, true);
            }
        } finally {
            LOG.info(Thread.currentThread().getName() + " stopped");
        }
    }
}