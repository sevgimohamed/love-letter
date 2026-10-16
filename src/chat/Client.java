package chat;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;


public class Client {

    public static void main(String[] args) throws Exception{
        Socket socket = new Socket("localhost", 5555);
        PrintWriter out = new PrintWriter(socket.getOutputStream(),true);
        new Receiver(socket).start();
        Scanner scanner = new Scanner(System.in);
        String zeile = "";
        while (!zeile.equals("bye")){
            zeile = scanner.nextLine();
            out.println(zeile);
        }
        socket.close();
    }
}

class Receiver extends Thread {
    private Socket socket;
    public Receiver(Socket socket) {
        this.socket = socket;
    }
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