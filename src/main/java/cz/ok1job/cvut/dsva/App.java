package cz.ok1job.cvut.dsva;

import cz.ok1job.cvut.dsva.utils.Clock;
import cz.ok1job.cvut.dsva.utils.enums.WorkerType;
import cz.ok1job.cvut.dsva.utils.network.TcpConnection;
import cz.ok1job.cvut.dsva.utils.network.TcpEchoServer;
import cz.ok1job.cvut.dsva.worker.Worker;
import cz.ok1job.cvut.dsva.utils.LOG;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class App extends Thread {
    private static final int WORKER_COUNT = 10;
    private final Clock clock;
    private final ExecutorService workerPool;

    public App() {
        this.clock = new Clock(0.01f, "ClockThread");
        AtomicInteger workerNumber = new AtomicInteger(-1);
        ThreadFactory workerFactory = runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("Worker-" + workerNumber.incrementAndGet());
            return thread;
        };
        this.workerPool = Executors.newFixedThreadPool(WORKER_COUNT, workerFactory);
        this.clock.start();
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
            for (int index = 0; index < WORKER_COUNT; index++) {
                workerPool.execute(() -> {
                    try {
                        runWorker(serverPort);
                    } catch (Throwable exception) {
                        LOG.error(Thread.currentThread().getName() + " crashed", exception, true);
                    }
                });
            }
            while (!isInterrupted()) {
                Thread.sleep(1);
            }
        } catch (IOException exception) {
            LOG.error("Cannot start TCP server", exception, true);
        } catch (InterruptedException exception) {
            interrupt();
        } finally {
            workerPool.shutdownNow();
            clock.interrupt();
            if (server != null) {
                try {
                    server.close();
                } catch (IOException exception) {
                    LOG.error("Cannot close TCP server", exception, true);
                }
            }
            try {
                workerPool.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException exception) {
                interrupt();
            }
            LOG.info("App stopped");
        }
    }

    private void runWorker(int port) {
        Worker worker = new Worker(WorkerType.NODE);
        LOG.info(
                Thread.currentThread().getName() + " started with ID " + worker.id() + " and type " + worker.getType());

        long counter = 0;
        try (TcpConnection connection = TcpConnection.connect("127.0.0.1", port)) {
            while (!Thread.currentThread().isInterrupted()) {
                counter++;
                LOG.debug(Thread.currentThread().getName() + " tick: " + counter);
                connection.send(worker.send(("test" + counter).getBytes()));
                worker.receive(connection.receive());
                clock.awaitTick();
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