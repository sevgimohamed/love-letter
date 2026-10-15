package chat;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class Client {
    public static void main(String[] args) throws IOException{
        String host = args.length > 0 ? args[0] : "localhost";
        int port= args.length > 1 ? Integer.parseInt(args[1]) : Server.defaultPort;

        try(Socket socket = new Socket(host,port); BufferedReader serverIn = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)); PrintWriter serverOut = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8); Reader console = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))){

            Thread read = new Thread(() -> {
                try {
                    String line;
                    while ((line = serverIn.readLine()) != null) {
                        System.out.println(line);
                    }
                    catch(IOException ignored){

                    }
                    System.out.println("Connection closed.");
                    System.exit(0);
            });
            reader.setDaemon(true);
            reader.start();
            String input;
            while((input = console.readLine()) != null) {
                serverOut.println(input);
                if (input.trim().equalsIgnoreCase("bye")){
                    break;
                }
            }
        }
    }
}
