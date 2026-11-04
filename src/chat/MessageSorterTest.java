package chat;

/**
 * kleiner Test für MessageSorter
 * prüft ob Chat- und Spielzeilen im richtigen Bereich landen
 */
public class MessageSorterTest {
    /**
     * probiert ein paar Zeilen aus und gibt OK oder FEHLER aus
     * @param args Startargumente (werden nicht benutzt)
     */
    public static void main(String[] args) {
        pruefe("[Spiel] Alice ist am Zug.", true);
        pruefe("[Hand] Deine Karten: Guard (1) ", true);
        pruefe("[Info] Bob hat: Priest (2) ", true);
        pruefe("[Score] Zum Sieg nötig: 7 Tokens. Alice 0, Bob 0", true);
        pruefe("[Fehler] Du bist nicht am Zug.", true);
        pruefe("[Hilfe] /create = Spiel erzeugen", true);
        pruefe("Alice: hallo zusammen", false);
        pruefe("[Direkt von Bob] hallo", false);
        pruefe("[Direkt an Alice] hallo", false);
        pruefe("welcome Alice", false);
        pruefe("Please enter your nickname", false);
    }

    /**
     * vergleicht das Ergebnis mit dem erwarteten Wert
     * @param zeile die Zeile vom Server
     * @param erwartet true, wenn die Zeile ein Spielereignis sein soll
     */
    private static void pruefe(String zeile, boolean erwartet) {
        boolean ergebnis = MessageSorter.isSpielZeile(zeile);
        if (ergebnis == erwartet) {
            System.out.println("OK:     " + zeile);
        } else {
            System.out.println("FEHLER: " + zeile);
        }
    }
}
