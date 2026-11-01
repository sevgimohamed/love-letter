package chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/** bedient auf dem Server genau einen Client */
public class ClientHandler extends Thread {
    /** Verbindung zum Client */
    private final Socket socket;
    /** zum Senden von Text an den Client */
    private PrintWriter out;
    /** Nickname des Clients */
    private String nickname;
    /** wenn der Client mit freiem Nickname angemeldet ist */
    private  boolean angemeldet = false;

    /** socket Verbindung zum Client */
    public ClientHandler(Socket socket) {
        this.socket = socket;
    }
    /** schickt eine Nachricht an diesen Client */
    public void send(String nachricht){
        out.println(nachricht);
    }
    /** gibt Nickname zurück */
    public String getNickname(){
        return nickname;
    }

    /** läuft automatisch nach start() */
    public void run() {
        try {
            //in = Nachrichten vom Client, out = Nachrichten an den Client
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
            //1. Nickname abfragen, bis er frei ist
            while (!angemeldet) {
                send("Please enter your nickname");
                nickname = in.readLine();
                if (nickname == null) {
                    return; // Client ist schon weg
                }
                nickname = nickname.trim();
                // leer oder mit Leerzeichen oder vergeben = nicht erlaubt
                angemeldet = !nickname.equals("") && !nickname.contains(" ") && Server.addClient(this);
                if (!angemeldet) {
                    send("Nickname is empty, contains spaces or is already taken.");
                }
            }
            // 2. Begrüßen, andere informieren
            send("welcome " + nickname);
            Server.sentToOthers(nickname + " joined the room", this);

            // 3. Jede Zeile an alle schicken, bis bye und Befehle ausführen
            String zeile = in.readLine();
            while (zeile != null && !zeile.equals("bye")){
                if(zeile.startsWith("/")) {
                    Commands.handle(this, zeile);
                }else {
                    Server.sendToAll(nickname + ": " + zeile);
                }
                zeile = in.readLine();
            }
        } catch (Exception e) {
            // Verbindung abgebrochen, Aufräumen in finally
        } finally {
            // 4. Immer ausführen: Client abmelden
            verlassen();
        }
    }

    /**
     * Meldet den Client ab
     * aus der Liste des Servers entfernen
     * Verbindung schließen
     */
    private void verlassen(){
        if (angemeldet){
            Server.removeClient(this);
            Server.sendToAll(nickname + " left the room");
        }
        try {
            socket.close();
        } catch (IOException e) {
            // beim Schließen nichts mehr zu tun, Fehler ignorieren
        }
    }
}