package chat;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;


/**
 * Chat-Client: das Programm, das jeder Teilnehmer startet
 * Tastatur lesen udn an den Sevrer schicken
 * zwei Threads, damit beides gleichzeitig läuft
 */
public class Client {

    /** verbindet sich mti Port 5555 und shcikt jede Eingabezeile an den Server */
    public static void main(String[] args) throws Exception{
        //mit dem Server verbinden
        Socket socket = new Socket("localhost", 5555);
        PrintWriter out = new PrintWriter(socket.getOutputStream(),true);
        // zweiter Thread: zeigt Nachrichten vom Sevrer an
        new Receiver(socket).start();
        //dieser Thread: Tastatur, Zeile an den Server schicken
        Scanner scanner = new Scanner(System.in);
        String zeile = "";
        while (!zeile.equals("bye")){
            zeile = scanner.nextLine();
            out.println(zeile);
        }
        socket.close();
    }
}

/**
 * zeigt alle Nachrichten vom Server an das Aufgabenfenster
 * eigener Thread, damit gleichzeitig getippt und gelesen werden kann
 */
class Receiver extends Thread {
    /** Verbindung zum Server */
    private Socket socket;
    /** erzeugt den Empfänger */
    public Receiver(Socket socket) {
        this.socket = socket;
    }
    /** liest ständig Zeilen vom Server und gibt sie aus und Programm beenden */
    @Override
    public void run(){
        try{
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            String zeile = in.readLine();
            while (zeile != null){
                System.out.println(zeile);
                zeile = in.readLine();
            }
        } catch (Exception e) {

        }System.exit(0);
    }
}