package chat;

import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;

/**
 * Server des Chats.
 * <ul>
 *   <li>wartet auf neue Clients</li>
 *   <li>startet für jeden Client einen eigenen {@link ClientHandler} (Thread)</li>
 *   <li>speichert alle angemeldeten Clients in einer Liste</li>
 *   <li>verteilt Nachrichten an die Clients</li>
 *   <li>alle Methoden sind {@code static}, weil es nur einen Server gibt</li>
 * </ul>
 */
public class Server {

    /** Liste aller angemeldeten Clients. */
    static ArrayList<ClientHandler> clients = new ArrayList<>();

    /**
     * Trägt einen Client in die Liste ein, falls sein Nickname frei ist.
     * <ul>
     *   <li>{@code synchronized}: immer nur ein Thread gleichzeitig an der Liste</li>
     *   <li>verhindert, dass zwei Clients denselben Nickname bekommen</li>
     * </ul>
     *
     * @param neu Client, der sich anmelden will
     * @return {@code true} = eingetragen, {@code false} = Nickname schon vergeben
     */
    static synchronized boolean addClient(ClientHandler neu) {
        for (ClientHandler c : clients) {
            if (c.getNickname().equals(neu.getNickname())) {
                return false; // Nickname schon vergeben
            }
        }
        clients.add(neu);
        return true;
    }

    /**
     * Entfernt einen Client aus der Liste (z. B. bei "bye").
     *
     * @param client Client, der gehen soll
     */
    static synchronized void removeClient(ClientHandler client) {
        clients.remove(client);
    }

    /**
     * Schickt eine Nachricht an alle angemeldeten Clients.
     *
     * @param nachricht Text der Nachricht
     */
    static synchronized void sendToAll(String nachricht) {
        for (ClientHandler c : clients) {
            c.send(nachricht);
        }
    }

    /**
     * Schickt eine Nachricht an alle Clients außer dem Absender.
     * <ul>
     *   <li>Beispiel: "joined the room"</li>
     *   <li>der neue Client bekommt stattdessen sein eigenes "welcome"</li>
     * </ul>
     *
     * @param nachricht Text der Nachricht
     * @param absender  Client, der die Nachricht nicht bekommt
     */
    static synchronized void sendToOthers(String nachricht, ClientHandler absender) {
        for (ClientHandler c : clients) {
            if (c != absender) {
                c.send(nachricht);
            }
        }
    }

    /**
     * Schickt eine Nachricht an genau einen Client (z. B. Direktnachricht oder geheime Handkarten).
     *
     * @param name      Nickname des Empfängers
     * @param nachricht Text der Nachricht
     * @return {@code true} = Client gefunden und Nachricht geschickt, {@code false} = es gibt ihn nicht
     */
    static synchronized boolean sendToName(String name, String nachricht) {
        for (ClientHandler c : clients) {
            if (c.getNickname().equals(name)) {
                c.send(nachricht);
                return true;
            }
        }
        return false;
    }

    /**
     * Startet den Server auf Port 5555.
     * <ul>
     *   <li>Endlosschleife: auf neue Clients warten</li>
     *   <li>pro Client ein {@link ClientHandler} als eigener Thread</li>
     * </ul>
     *
     * @param args nicht benutzt
     * @throws Exception wenn der Port nicht geöffnet werden kann (z. B. schon belegt)
     */
    public static void main(String[] args) throws Exception {
        ServerSocket serverSocket = new ServerSocket(5555);
        System.out.println("Server läuft");
        while (true) {
            Socket socket = serverSocket.accept(); // wartet auf neuen Client
            new ClientHandler(socket).start();     // eigener Thread pro Client
        }
    }
}
