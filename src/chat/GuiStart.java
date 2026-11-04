package chat;

import javafx.application.Application;

/**
 * Startklasse für die grafische Oberfläche
 * Main-Class im GUI-JAR
 * muss eine eigene Klasse sein, die nicht von Application erbt, sonst startet das JAR nicht
 */
public class GuiStart {
    /**
     * startet die JavaFX-Oberfläche
     * @param args Startargumente: optional der Name des Servers (sonst localhost)
     */
    public static void main(String[] args) {
        Application.launch(GuiClient.class, args);
    }
}