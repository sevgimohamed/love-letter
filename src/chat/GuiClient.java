package chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * die grafische Oberfläche für den Chat und das Spiel
 * oben der Chat, unten die Spielereignisse
 * unten das Eingabefeld mit dem Senden-Knopf
 * der Server bleibt unverändert, es gelten dieselben Befehle wie auf der Kommandozeile
 */
public class GuiClient extends Application {
    /** Verbindung zum Server */
    private Socket socket;
    /** zum Senden von Text an den Server */
    private PrintWriter out;
    /** Ausgabebereich für den Chat (globale und private Nachrichten) */
    private TextArea chatBereich = new TextArea();
    /** Ausgabebereich für die Spielereignisse */
    private TextArea spielBereich = new TextArea();
    /** Eingabefeld für Nachrichten und Befehle */
    private TextField eingabe = new TextField();
    /** Knopf zum Absenden */
    private Button sendenKnopf = new Button("Senden");

    /**
     * baut das Fenster auf und verbindet sich mit dem Server
     * @param stage das Fenster
     */
    @Override
    public void start(Stage stage) {
        chatBereich.setEditable(false);
        chatBereich.setWrapText(true);
        spielBereich.setEditable(false);
        spielBereich.setWrapText(true);
        eingabe.setPromptText("Nachricht oder Befehl, z.Bsp. /help");

        // oben der Chat, darunter die Spielereignisse
        VBox chatBox = new VBox(5, new Label("Chat"), chatBereich);
        VBox spielBox = new VBox(5, new Label("Spielereignisse"), spielBereich);
        VBox.setVgrow(chatBereich, Priority.ALWAYS);
        VBox.setVgrow(spielBereich, Priority.ALWAYS);
        VBox mitte = new VBox(10, chatBox, spielBox);
        VBox.setVgrow(chatBox, Priority.ALWAYS);
        VBox.setVgrow(spielBox, Priority.ALWAYS);

        // unten das Eingabefeld und der Knopf
        HBox unten = new HBox(5, eingabe, sendenKnopf);
        HBox.setHgrow(eingabe, Priority.ALWAYS);

        BorderPane wurzel = new BorderPane();
        wurzel.setPadding(new Insets(10));

        // der ganze Hintergrund ist rosa
        wurzel.setStyle("-fx-background-color: mistyrose;");

        wurzel.setCenter(mitte);
        wurzel.setBottom(unten);
        BorderPane.setMargin(unten, new Insets(10, 0, 0, 0));

        // rechts das Design: ein rotes Herz und der Titel
        Label herz = new Label("\u2665");
        herz.setStyle("-fx-font-size: 90px; -fx-text-fill: crimson;");
        Label titel = new Label("Love Letter");
        titel.setStyle("-fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: crimson;");
        VBox design = new VBox(10, herz, titel);
        design.setAlignment(Pos.CENTER);
        design.setPrefWidth(200);
        wurzel.setRight(design);
        BorderPane.setMargin(design, new Insets(0, 0, 0, 10));

        // Knopf und Enter schicken beide ab
        sendenKnopf.setOnAction(e -> senden());
        eingabe.setOnAction(e -> senden());

        stage.setTitle("Love Letter");
        stage.setScene(new Scene(wurzel, 900, 600));
        stage.show();

        verbinden();
    }

    /**
     * verbindet sich mit dem Server auf Port 5555
     * der Name des Servers kann als Startargument angegeben werden, sonst localhost
     * startet einen zweiten Thread, der die Nachrichten vom Server liest
     */
    private void verbinden() {
        String host = "localhost";
        if (!getParameters().getRaw().isEmpty()) {
            host = getParameters().getRaw().get(0);
        }
        try {
            socket = new Socket(host, 5555);
            out = new PrintWriter(socket.getOutputStream(), true);
        } catch (IOException e) {
            chatBereich.appendText("Keine Verbindung zum Server (" + host + ":5555). Ist der Server gestartet?\n");
            eingabe.setDisable(true);
            sendenKnopf.setDisable(true);
            return;
        }
        Thread leser = new Thread(() -> lesen());
        leser.setDaemon(true);
        leser.start();
    }

    /**
     * liest ständig Zeilen vom Server und zeigt sie an
     * läuft in einem eigenen Thread, damit die Oberfläche nicht hängt
     */
    private void lesen() {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            String zeile = in.readLine();
            while (zeile != null) {
                String text = zeile;
                // Änderungen an der Oberfläche müssen im JavaFX-Thread passieren
                Platform.runLater(() -> zeigeAn(text));
                zeile = in.readLine();
            }
        } catch (IOException e) {
            // Verbindung beendet
        }
        Platform.runLater(() -> chatBereich.appendText("Die Verbindung zum Server ist beendet.\n"));
    }

    /**
     * zeigt eine Zeile im passenden Bereich an
     * @param zeile die Zeile vom Server
     */
    private void zeigeAn(String zeile) {
        if (MessageSorter.isSpielZeile(zeile)) {
            spielBereich.appendText(zeile + "\n");
        } else {
            chatBereich.appendText(zeile + "\n");
        }
    }

    /**
     * schickt den Text aus dem Eingabefeld an den Server
     * bei bye wird auch das Fenster geschlossen
     */
    private void senden() {
        String text = eingabe.getText().trim();
        if (text.isEmpty() || out == null) {
            return;
        }
        out.println(text);
        eingabe.clear();
        if (text.equals("bye")) {
            Platform.exit();
        }
    }

    /**
     * wird beim Schließen des Fensters aufgerufen
     * schließt die Verbindung zum Server
     */
    @Override
    public void stop() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            // nichts mehr zu tun
        }
    }
}
