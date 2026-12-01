package cz.ok1job.cvut.proj.utils.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class TcpEchoServer implements AutoCloseable {
    private static final int MAX_PACKET_SIZE = 16 * 1024 * 1024;

    private final ServerSocket serverSocket;
    private final ExecutorService clientPool = Executors.newCachedThreadPool();
    private final Thread acceptThread;

    public TcpEchoServer(int port) throws IOException {
        this.serverSocket = new ServerSocket(port);
        this.acceptThread = new Thread(this::acceptClients, "TcpEchoServer");
    }

    public int port() {
        return serverSocket.getLocalPort();
    }

    public void start() {
        acceptThread.start();
    }

    private void acceptClients() {
        try {
            while (!serverSocket.isClosed()) {
                Socket socket = serverSocket.accept();
                clientPool.submit(() -> echo(socket));
            }
        } catch (IOException exception) {
            if (!serverSocket.isClosed()) {
                throw new IllegalStateException("TCP server stopped unexpectedly", exception);
            }
        }
    }

    private void echo(Socket socket) {
        try (socket;
                DataInputStream input = new DataInputStream(socket.getInputStream());
                DataOutputStream output = new DataOutputStream(socket.getOutputStream())) {
            while (!socket.isClosed()) {
                byte[] packet = readPacket(input);
                writePacket(output, packet);
            }
        } catch (EOFException ignored) {
            // Client closed its connection.
        } catch (IOException exception) {
            if (!serverSocket.isClosed()) {
                throw new IllegalStateException("TCP client connection failed", exception);
            }
        }
    }

    static void writePacket(DataOutputStream output, byte[] packet) throws IOException {
        NetworkDelay.await();
        output.writeInt(packet.length);
        output.write(packet);
        output.flush();
    }

    static byte[] readPacket(DataInputStream input) throws IOException {
        int packetLength = input.readInt();
        if (packetLength < INetwork.HEADER_SIZE || packetLength > MAX_PACKET_SIZE) {
            throw new IOException("Invalid TCP packet length: " + packetLength);
        }

        byte[] packet = input.readNBytes(packetLength);
        if (packet.length != packetLength) {
            throw new EOFException("TCP packet ended before its payload was complete");
        }
        return packet;
    }

    @Override
    public void close() throws IOException {
        serverSocket.close();
        clientPool.shutdownNow();
    }
}
