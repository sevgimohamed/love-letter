package chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Bedient auf dem Server genau einen Client.
 * <ul>
 *   <li>ein Handler pro Client, läuft als eigener Thread ({@code extends Thread})</li>
 *   <li>so können alle Clients gleichzeitig chatten</li>
 * </ul>
 * Ablauf in {@link #run()}:
 * <ol>
 *   <li>Nickname abfragen, bis er frei ist</li>
 *   <li>Client begrüßen, andere informieren</li>
 *   <li>Zeilen weiterleiten: Befehle (mit "/") an {@link Commands}, alles andere an alle, bis "bye" kommt</li>
 *   <li>Client abmelden, Verbindung schließen</li>
 * </ol>
 */
public class ClientHandler extends Thread {

    /** Verbindung zum Client. */
    private final Socket socket;

    /** Zum Senden von Text an den Client. */
    private PrintWriter out;

    /** Nickname des Clients ({@code null}, bis er gewählt ist). */
    private String nickname;

    /** {@code true}, wenn der Client mit freiem Nickname angemeldet ist. */
    private boolean angemeldet = false;

    /**
     * Erzeugt einen Handler für einen Client (Thread startet später mit {@code start()}).
     *
     * @param socket Verbindung zum Client
     */
    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    /**
     * Schickt eine Nachricht an diesen Client.
     *
     * @param nachricht Text der Nachricht
     */
    public void send(String nachricht) {
        out.println(nachricht);
    }

    /**
     * Gibt den Nickname zurück.
     *
     * @return Nickname, oder {@code null}, wenn noch keiner gewählt wurde
     */
    public String getNickname() {
        return nickname;
    }

    /**
     * Läuft automatisch nach {@code start()}: die ganze Unterhaltung mit dem Client.
     */
    @Override
    public void run() {
        try {
            // in = Nachrichten vom Client, out = Nachrichten an den Client
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            // 1. Nickname abfragen, bis er frei ist
            while (!angemeldet) {
                send("Please enter your nickname");
                nickname = in.readLine();
                if (nickname == null) {
                    return; // Client ist schon weg
                }
                nickname = nickname.trim();
                // leer, mit Leerzeichen oder vergeben = nicht erlaubt
                angemeldet = !nickname.equals("") && !nickname.contains(" ") && Server.addClient(this);
                if (!angemeldet) {
                    send("Nickname is empty, contains spaces or is already taken.");
                }
            }

            // 2. Begrüßen, andere informieren
            send("welcome " + nickname);
            Server.sendToOthers(nickname + " joined the room", this);

            // 3. Befehle ausführen, alles andere an alle schicken, bis "bye"
            String zeile = in.readLine();
            while (zeile != null && !zeile.equals("bye")) {
                if (zeile.startsWith("/")) {
                    try {
                        Commands.handle(this, zeile);
                    } catch (Exception e) {
                        send("[Fehler] Beim Ausführen des Befehls ist etwas schiefgelaufen.");
                    }
                } else {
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
     * Meldet den Client ab.
     * <ul>
     *   <li>aus der Liste des Servers entfernen</li>
     *   <li>aus dem Spiel nehmen (falls er mitspielt)</li>
     *   <li>den anderen "left the room" schicken</li>
     *   <li>Verbindung schließen</li>
     * </ul>
     */
    private void verlassen() {
        if (angemeldet) {
            Server.removeClient(this);
            Commands.playerLeft(nickname);
            Server.sendToAll(nickname + " left the room");
        }
        try {
            socket.close();
        } catch (IOException e) {
            // beim Schließen nichts mehr zu tun, Fehler ignorieren
        }
    }
}
