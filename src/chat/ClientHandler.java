package chat;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final Server server;
    private PrintWriter out;
    private String name;

    public ClientHandler(Socket socket, Server server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

            out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            if (!login(in)) {
                return;
            }
            out.println("welcome " + name);
            server.broadcastExcept(name + "joined the room", this);
            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                if (line.equalsIgnoreCase("bye")) {
                    break;
                }
                server.broadcast(name + ": " + line);
            }
        catch(IOException e){

            } finally{
                disconnect();
            }
        }
        private boolean login (BufferedReader in) throws IOException {
            out.println("Please enter your nickname:");
            String line;
            while ((line = in.readLine()) != null) {
                String candidate = line.trim();
                if (candidate.isEmpty() || candidate.contains(" "))
                    out.println("Invalid nickname (no spaces, not empty). Try again:");
            } else if (candidate.equalsIgnoreCase("bye")) {
                return false;
            } else if (server.register(candidate, this)) {
                name = candidate;
                return true;
            } else {
                out.println("Nickname '" + candidate + "' is already taken. Try again:");
            }
            return false;
        }
        public synchronized void send(String message) {
            if (out != null) {
                out.println(message);
            }
        }
        private void disconnect() {
            if (name != null) {
                server.unregister(name);
                server.broadcast(name + " left the room");
            }
            try {
                socket.close();
            } catch (IOException ignored) {

            }
        }

    }
}
