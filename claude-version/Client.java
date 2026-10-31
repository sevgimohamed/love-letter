package chat;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

/**
 * Chat-Client: das Programm, das jeder Teilnehmer startet.
 * <ul>
 *   <li>Eingabe: Tastatur lesen und an den Server schicken ({@link #main})</li>
 *   <li>Ausgabe: Nachrichten vom Server anzeigen ({@link Receiver})</li>
 *   <li>zwei Threads, damit beides gleichzeitig läuft</li>
 * </ul>
 */
public class Client {

    /**
     * Verbindet sich mit {@code localhost}, Port 5555, und schickt jede Eingabezeile an den Server.
     * <ul>
     *   <li>"bye" beendet den Chat</li>
     * </ul>
     *
     * @param args nicht benutzt
     * @throws Exception wenn keine Verbindung möglich ist (z. B. Server nicht gestartet)
     */
    public static void main(String[] args) throws Exception {
        // mit dem Server verbinden
        Socket socket = new Socket("localhost", 5555);
        PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

        // zweiter Thread: zeigt Nachrichten vom Server an
        new Receiver(socket).start();

        // dieser Thread: Tastatur lesen, Zeile an den Server schicken
        Scanner scanner = new Scanner(System.in);
        String zeile = "";
        while (!zeile.equals("bye")) {
            zeile = scanner.nextLine();
            out.println(zeile);
        }
        socket.close();
    }
}

/**
 * Zeigt alle Nachrichten vom Server an (das "Ausgabefenster").
 * <ul>
 *   <li>eigener Thread, damit gleichzeitig getippt und gelesen werden kann</li>
 * </ul>
 */
class Receiver extends Thread {

    /** Verbindung zum Server. */
    private Socket socket;

    /**
     * Erzeugt den Empfänger.
     *
     * @param socket Verbindung zum Server
     */
    public Receiver(Socket socket) {
        this.socket = socket;
    }

    /**
     * Liest ständig Zeilen vom Server und gibt sie aus.
     * <ul>
     *   <li>Verbindung zu: Programm beenden</li>
     * </ul>
     */
    @Override
    public void run() {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            String zeile = in.readLine();
            while (zeile != null) {
                System.out.println(zeile);
                zeile = in.readLine();
            }
        } catch (Exception e) {
            // Verbindung geschlossen, Programm wird gleich beendet
        }
        System.exit(0);
    }
}
