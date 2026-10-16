
package chat;

import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;

public class Server {

    static ArrayList<ClientHandler> clients = new ArrayList<>();

    static synchronized boolean addClient(ClientHandler neu) {
        for (ClientHandler c : clients) {
            if (c.getNickname().equals(neu.getNickname())) {
                return false;
            }
        }
        clients.add(neu);
        return true;
    }

    static synchronized void removeClient(ClientHandler client) {
        clients.remove(client);
    }

    static synchronized void sendToAll(String nachricht) {
        for (ClientHandler c : clients) {
            c.send(nachricht);
        }
    }

    static synchronized void sentToOthers(String nachricht, ClientHandler absender) {
        for (ClientHandler c : clients) {
            if (c != absender) {
                c.send(nachricht);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        ServerSocket serverSocket = new ServerSocket(5555);
        System.out.println("Server läuft");
        while (true) {
            Socket socket = serverSocket.accept();
            new ClientHandler(socket).start();
        }
    }
}
