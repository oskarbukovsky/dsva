package cz.ok1job.cvut.dsva.utils.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

public final class TcpConnection implements AutoCloseable {
    private final Socket socket;
    private final DataInputStream input;
    private final DataOutputStream output;

    private TcpConnection(Socket socket) throws IOException {
        this.socket = socket;
        this.input = new DataInputStream(socket.getInputStream());
        this.output = new DataOutputStream(socket.getOutputStream());
    }

    public static TcpConnection connect(String host, int port) throws IOException {
        return new TcpConnection(new Socket(host, port));
    }

    public void send(byte[] packet) throws IOException {
        TcpEchoServer.writePacket(output, packet);
    }

    public byte[] receive() throws IOException {
        return TcpEchoServer.readPacket(input);
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
