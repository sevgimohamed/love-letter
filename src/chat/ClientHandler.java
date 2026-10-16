package chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;


public class ClientHandler extends Thread {
    private final Socket socket;
    private PrintWriter out;
    private String nickname;
    private  boolean angemeldet = false;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }
    public void send(String nachricht){
        out.println(nachricht);
    }
    public String getNickname(){
        return nickname;
    }

    public void run() {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
            while (!angemeldet) {
                send("Please enter your nickname");
                nickname = in.readLine();
                if (nickname == null) {
                    return;
                }
                angemeldet = Server.addClient(this);
                if (!angemeldet) {
                    send("Nickname already taken.");
                }
            }
            send("welcome " + nickname);
            Server.sentToOthers(nickname + " joined the room", this);
            String zeile = in.readLine();
            while (zeile != null && !zeile.equals("bye")){
                Server.sendToAll(nickname + ": " + zeile);
                zeile = in.readLine();
            }
        } catch (Exception e) {

        } finally {
            verlassen();
        }
    }
        private void verlassen(){
            if (angemeldet){
                Server.removeClient(this);
                Server.sendToAll(nickname + " left the room");
            }
            try {
                socket.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

}