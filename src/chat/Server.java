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

}
