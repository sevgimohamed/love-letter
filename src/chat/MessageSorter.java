package chat;

/**
 * sortiert die Zeilen vom Server in die zwei Bereiche der Oberfläche
 * Spielzeilen beginnen mit einem Kürzel wie [Spiel] oder [Hand]
 * alles andere (normale Chatnachrichten, [Direkt von X]) kommt in den Chat
 */
public class MessageSorter {
    /** die Kürzel, die zu den Spielereignissen gehören */
    private static final String[] SPIEL_KUERZEL = {"[Spiel]", "[Hand]", "[Info]", "[Score]", "[Fehler]", "[Hilfe]"};

    /**
     * prüft ob eine Zeile ein Spielereignis ist
     * @param zeile die Zeile vom Server
     * @return true, wenn die Zeile in den Bereich für Spielereignisse gehört
     */
    public static boolean isSpielZeile(String zeile) {
        for (String kuerzel : SPIEL_KUERZEL) {
            if (zeile.startsWith(kuerzel)) {
                return true;
            }
        }
        return false;
    }
}