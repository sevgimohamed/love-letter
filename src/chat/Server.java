
package chat;

import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;

/** Der Server des Chats; wartet auf neue Clients und startet für jeden Client einen eigenen Link */
public class Server {

    /** Liste aller Clients, die gerade angemeldet sind. */
    static ArrayList<ClientHandler> clients = new ArrayList<>();

    /** Trägt einen Client in die Liste ein. falls sein Nickname frei ist und verhindert, dass 2 Clients denselben Namen haben */
    static synchronized boolean addClient(ClientHandler neu) {
        for (ClientHandler c : clients) {
            if (c.getNickname().equals(neu.getNickname())) {
                return false;
            }
        }
        clients.add(neu);
        return true;
    }

    /** Entfernt einen Client aus der Liste z.Bsp. Bye */
    static synchronized void removeClient(ClientHandler client) {
        clients.remove(client);
    }

    /** schickt eine Nachricht an alle angemeldeten Clients */
    static synchronized void sendToAll(String nachricht) {
        for (ClientHandler c : clients) {
            c.send(nachricht);
        }
    }

    /** schickt eine Nachricht an alle Clients außer dem Absender */
    static synchronized void sentToOthers(String nachricht, ClientHandler absender) {
        for (ClientHandler c : clients) {
            if (c != absender) {
                c.send(nachricht);
            }
        }
    }

    /** startet den Server auf Port 5555 */
    public static void main(String[] args) throws Exception {
        ServerSocket serverSocket = new ServerSocket(5555);
        System.out.println("Server läuft");
        while (true) {
            Socket socket = serverSocket.accept(); // wartet auf neuen Client
            new ClientHandler(socket).start(); // eigener Thread pro Client
        }
    }
    /** schickt eine Nachricht an genau einen Client */
    static synchronized boolean sendToName(String name, String nachricht){
        for(ClientHandler c : clients){
            if(c.getNickname().equals(name)){
                c.send(nachricht);
                return true;
            }
        }
        return false;
    }
}
