package chat;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Server {

    public static final int defaultPort = 5000;
    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private final int port;
    public Server(int port){
        this.port = port;
    }
    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server läuft auf Port "+ port);
            while (true){
                Socket socket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(socket, this);
                Thread t = new Thread(handler);
                t.setDaemon(true);
                t.start();
            }
        }
    }
    public boolean register(String name, ClientHandler handler){
        return clients.putIfAbsent(name, handler) == null;
    }
    public void unregister(String name) {
        clients.remove(name);
    }
}
