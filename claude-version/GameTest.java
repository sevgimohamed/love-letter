package chat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

/**
 * Test für Game (ohne Netzwerk).
 * <ul>
 *   <li>spielt viele komplette Spiele mit zufälligen, erlaubten Zügen</li>
 *   <li>prüft: kein Absturz, jedes Spiel endet, immer gibt es einen erlaubten Zug</li>
 *   <li>prüft einige Fehlermeldungen</li>
 * </ul>
 */
public class GameTest {

    /** Zufall für die Wahl der Züge. */
    private static Random zufall = new Random();

    /**
     * Startet den Test.
     *
     * @param args wird nicht benutzt
     */
    public static void main(String[] args) {
        int fehler = 0;
        for (int anzahl = 2; anzahl <= 4; anzahl++) {
            for (int nummer = 0; nummer < 300; nummer++) {
                String ergebnis = spieleEinSpiel(anzahl);
                if (ergebnis != null) {
                    System.out.println("FEHLER (" + anzahl + " Spieler): " + ergebnis);
                    fehler = fehler + 1;
                }
            }
        }
        fehler = fehler + testeFehlermeldungen();
        for (int i = 0; i < 50; i++) {
            fehler = fehler + testeKarten();
        }
        fehler = fehler + testeOccultistKette();
        if (fehler == 0) {
            System.out.println("Alle Tests bestanden.");
        } else {
            System.out.println(fehler + " Fehler gefunden.");
        }
    }

    /**
     * Spielt ein ganzes Spiel mit zufälligen Zügen.
     *
     * @param anzahl Anzahl der Spieler
     * @return {@code null}, wenn alles gut ging, sonst eine Fehlerbeschreibung
     */
    private static String spieleEinSpiel(int anzahl) {
        Game game = new Game();
        for (int i = 0; i < anzahl; i++) {
            game.addPlayer(new Player("P" + i));
        }
        try {
            game.startGame();
            int zuege = 0;
            while (!game.isFinished()) {
                zuege = zuege + 1;
                if (zuege > 5000) {
                    return "Spiel endet nicht";
                }
                if (anzahl >= 3 && zufall.nextInt(80) == 0) {
                    int wer = zufall.nextInt(game.getPlayers().size());
                    if (game.leave(game.getPlayers().get(wer).getName())) {
                        return null;
                    }
                    if (game.isFinished()) {
                        return null;
                    }
                }
                if (!spieleEinenZug(game)) {
                    return "Kein erlaubter Zug für " + game.getCurrentPlayer().getName()
                            + " mit " + game.getCurrentPlayer().handToText();
                }
            }
        } catch (Exception e) {
            return "Exception: " + e;
        }
        return null;
    }

    /**
     * Probiert zufällige Züge, bis einer erlaubt ist.
     *
     * @param game das Spiel
     * @return {@code true}, wenn ein Zug geklappt hat
     */
    private static boolean spieleEinenZug(Game game) {
        Player player = game.getCurrentPlayer();
        ArrayList<String> zuege = new ArrayList<>();
        String[] extras = {"", "priest", "baron", "kopieren", "kopieren priest", "kopieren guard"};
        for (Card card : player.getHand()) {
            String karte = card.getName().replace(" ", "");
            for (Player ziel : game.getPlayers()) {
                for (String extra : extras) {
                    zuege.add(karte + "|" + ziel.getName() + "|" + extra);
                }
            }
            for (String extra : extras) {
                zuege.add(karte + "||" + extra);
            }
        }
        Collections.shuffle(zuege, zufall);
        for (String zug : zuege) {
            String[] teile = zug.split("\\|", -1);
            if (game.play(player.getName(), teile[0], teile[1], teile[2]) == null) {
                return true;
            }
        }
        return false;
    }

    /**
     * Prüft ein paar Fehlermeldungen.
     *
     * @return Anzahl der Fehler
     */
    private static int testeFehlermeldungen() {
        Game game = new Game();
        game.addPlayer(new Player("A"));
        game.addPlayer(new Player("B"));
        int fehler = 0;
        fehler = fehler + pruefe("Spiel nicht gestartet", game.play("A", "guard", "", "") != null);
        game.startGame();
        Player dran = game.getCurrentPlayer();
        String anderer = "A";
        if (dran.getName().equals("A")) {
            anderer = "B";
        }
        fehler = fehler + pruefe("falscher Spieler", game.play(anderer, "guard", "", "") != null);
        fehler = fehler + pruefe("unbekannte Karte", game.play(dran.getName(), "xyz", "", "") != null);
        fehler = fehler + pruefe("unbekannter Spieler", game.play("Z", "guard", "", "") != null);
        return fehler;
    }

    /**
     * Testet eine Kette von Wiederbelebungen mit zwei Occultists (viele Wiederholungen,
     * weil die neuen Karten zufällig sind).
     * <ul>
     *   <li>die Runde darf nicht enden, solange mindestens zwei Spieler dabei sind</li>
     * </ul>
     *
     * @return Anzahl der Fehler
     */
    private static int testeOccultistKette() {
        int fehler = 0;
        for (int i = 0; i < 20000; i++) {
            Game game = neuesSpiel();
            Player cur = game.getCurrentPlayer();
            Player zweiter = nach(game, 1);
            Player ziel = nach(game, 2);
            setHand(cur, "Occultist", "Phantom");
            game.play(cur.getName(), "occultist", "", "");
            setHand(zweiter, "Occultist", "Phantom");
            game.play(zweiter.getName(), "occultist", "", "");
            setHand(ziel, "Guard", "Priest");
            game.play(ziel.getName(), "guard", cur.getName(), "phantom");
            int dabei = 0;
            int tokens = 0;
            for (Player player : game.getPlayers()) {
                tokens = tokens + player.getTokens();
                if (!player.isEliminated()) {
                    dabei = dabei + 1;
                }
            }
            if (tokens > 0 && dabei > 1) {
                fehler = fehler + 1;
            }
        }
        return pruefe("Occultist-Kette: Runde endet nicht zu früh", fehler == 0);
    }

    /** Namen der Karten für {@link #karte(String)}. */
    private static final String[] NAMEN = {"Guard", "Priest", "Handmaid", "Princess", "Occultist",
            "Phantom", "Black Mark", "Mirror", "Countess", "King", "Doppelganger"};

    /** Werte der Karten (gleiche Reihenfolge wie {@link #NAMEN}). */
    private static final int[] WERTE = {1, 2, 4, 8, 3, 0, 5, 4, 7, 6, 0};

    /**
     * Erzeugt eine Karte mit dem richtigen Wert.
     *
     * @param name Name der Karte
     * @return die neue Karte
     */
    private static Card karte(String name) {
        for (int i = 0; i < NAMEN.length; i++) {
            if (NAMEN[i].equals(name)) {
                return new Card(name, WERTE[i]);
            }
        }
        return new Card(name, 0);
    }

    /**
     * Setzt die Handkarten eines Spielers fest.
     *
     * @param player der Spieler
     * @param namen  die Namen der Karten
     */
    private static void setHand(Player player, String... namen) {
        player.getHand().clear();
        for (String name : namen) {
            player.addCard(karte(name));
        }
    }

    /**
     * Startet ein Spiel mit 3 Spielern (P0, P1, P2) für einen gezielten Test.
     *
     * @return das gestartete Spiel
     */
    private static Game neuesSpiel() {
        Game game = new Game();
        for (int i = 0; i < 3; i++) {
            game.addPlayer(new Player("P" + i));
        }
        game.startGame();
        return game;
    }

    /**
     * Gibt den Spieler zurück, der {@code schritt} Plätze nach dem Spieler am Zug sitzt.
     *
     * @param game    das Spiel
     * @param schritt 1 = nächster Spieler, 2 = übernächster
     * @return der Spieler
     */
    private static Player nach(Game game, int schritt) {
        int index = game.getPlayers().indexOf(game.getCurrentPlayer());
        return game.getPlayers().get((index + schritt) % 3);
    }

    /**
     * Testet die Wirkung einzelner Karten mit festen Handkarten.
     *
     * @return Anzahl der Fehler
     */
    private static int testeKarten() {
        int fehler = 0;
        Player zweiter = null;

        // Guard trifft
        Game game = neuesSpiel();
        Player cur = game.getCurrentPlayer();
        Player ziel = nach(game, 1);
        setHand(cur, "Guard", "Handmaid");
        setHand(ziel, "Priest");
        game.play(cur.getName(), "guard", ziel.getName(), "priest");
        fehler = fehler + pruefe("Guard trifft", ziel.isEliminated());

        // Handmaid schützt
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        setHand(cur, "Handmaid", "Priest");
        game.play(cur.getName(), "handmaid", "", "");
        Player naechster = game.getCurrentPlayer();
        setHand(naechster, "Guard", "Priest");
        fehler = fehler + pruefe("Handmaid schützt", game.play(naechster.getName(), "guard", cur.getName(), "priest") != null);

        // Countess-Regel
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        setHand(cur, "Countess", "King");
        fehler = fehler + pruefe("Countess-Regel", game.play(cur.getName(), "king", nach(game, 1).getName(), "") != null);

        // Mirror (aktiv) wirft Guard zurück: der Spieler, der den Guard spielt, scheidet aus
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        ziel = nach(game, 1);
        setHand(cur, "Guard", "Priest");
        setHand(ziel, "Princess");
        ziel.setMirrorActive(true);
        game.play(cur.getName(), "guard", ziel.getName(), "princess");
        fehler = fehler + pruefe("Mirror: Ziel überlebt", !ziel.isEliminated());
        fehler = fehler + pruefe("Mirror: Mirror verbraucht", !ziel.isMirrorActive());

        // Mirror auf der Hand: wird abgelegt, Spieler zieht danach 2 Karten
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        ziel = nach(game, 1);
        setHand(cur, "Priest", "Handmaid");
        setHand(ziel, "Mirror");
        game.play(cur.getName(), "priest", ziel.getName(), "");
        fehler = fehler + pruefe("Mirror auf der Hand abgelegt", ziel.getDiscardPile().size() == 1);
        fehler = fehler + pruefe("Mirror: danach 2 Karten", game.getCurrentPlayer() == ziel && ziel.getHand().size() == 2);

        // Mirror (aktiv): Guard wird auf den Angreifer selbst gelenkt, dessen Rest-Karte stimmt -> er scheidet aus
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        ziel = nach(game, 1);
        setHand(cur, "Guard", "Princess");
        setHand(ziel, "Priest");
        ziel.setMirrorActive(true);
        game.play(cur.getName(), "guard", ziel.getName(), "princess");
        fehler = fehler + pruefe("Mirror: Angreifer scheidet aus", cur.isEliminated());

        // Mirror bleibt aktiv, auch wenn der Spieler wieder dran ist (einmalig, bis ein Effekt kommt)
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        setHand(cur, "Mirror", "Handmaid");
        game.play(cur.getName(), "mirror", "", "");
        fehler = fehler + pruefe("Mirror aktiv nach dem Spielen", cur.isMirrorActive());

        // Phantom ohne ungeschütztes Ziel kann nicht gespielt werden (außer beide Karten sind Phantome)
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        nach(game, 1).setProtected(true);
        nach(game, 2).setProtected(true);
        setHand(cur, "Phantom", "Handmaid");
        fehler = fehler + pruefe("Phantom ohne Ziel nicht spielbar", game.play(cur.getName(), "phantom", "", "") != null);
        setHand(cur, "Phantom", "Phantom");
        fehler = fehler + pruefe("Zwei Phantome gehen", game.play(cur.getName(), "phantom", "", "") == null);

        // Zwei Occultists: der Occultist der anderen Person belebt den Spieler
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        zweiter = nach(game, 1);
        ziel = nach(game, 2);
        setHand(cur, "Occultist", "Phantom");
        game.play(cur.getName(), "occultist", "", "");
        setHand(zweiter, "Occultist", "Phantom");
        game.play(zweiter.getName(), "occultist", "", "");
        setHand(ziel, "Guard", "Priest");
        game.play(ziel.getName(), "guard", cur.getName(), "phantom");
        fehler = fehler + pruefe("Mehrere Occultists: Spieler lebt", !cur.isEliminated());
        fehler = fehler + pruefe("Mehrere Occultists: einer wurde benutzt", hatAbgelegt(zweiter, "Occultist"));

        // Spieler verlässt das Spiel (3 Spieler): Spiel läuft weiter
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        ziel = nach(game, 1);
        boolean zuEnde = game.leave(ziel.getName());
        fehler = fehler + pruefe("Verlassen bei 3 Spielern", !zuEnde && game.getPlayers().size() == 2
                && game.getPlayers().contains(cur));

        // Der Spieler am Zug verlässt das Spiel: ein anderer ist dran
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        game.leave(cur.getName());
        fehler = fehler + pruefe("Spieler am Zug geht", game.getCurrentPlayer() != cur
                && game.getPlayers().contains(game.getCurrentPlayer()));

        // Verlassen bei 2 Spielern: Spiel ist zu Ende
        Game klein = new Game();
        klein.addPlayer(new Player("A"));
        klein.addPlayer(new Player("B"));
        klein.startGame();
        fehler = fehler + pruefe("Verlassen bei 2 Spielern", klein.leave("A"));

        // Black Mark: markierter Spieler scheidet aus -> Runde endet, Black-Mark-Spieler bekommt Token
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        zweiter = nach(game, 1);
        ziel = nach(game, 2);
        setHand(cur, "Black Mark", "Handmaid");
        game.play(cur.getName(), "blackmark", ziel.getName(), "");
        setHand(zweiter, "Guard", "Priest");
        setHand(ziel, "Princess");
        game.play(zweiter.getName(), "guard", ziel.getName(), "princess");
        fehler = fehler + pruefe("Black Mark: Token", cur.getTokens() == 1 && zweiter.getTokens() == 0);

        // Occultist: nächster Spieler, der ausscheiden würde, wird wiederbelebt
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        zweiter = nach(game, 1);
        ziel = nach(game, 2);
        setHand(cur, "Occultist", "Phantom");
        game.play(cur.getName(), "occultist", "", "");
        setHand(zweiter, "Guard", "Priest");
        setHand(ziel, "Princess");
        game.play(zweiter.getName(), "guard", ziel.getName(), "princess");
        fehler = fehler + pruefe("Occultist: Ziel lebt", !ziel.isEliminated());
        fehler = fehler + pruefe("Occultist: sofort am Zug", game.getCurrentPlayer() == ziel);
        fehler = fehler + pruefe("Occultist: auf dem Ablagestapel", hatAbgelegt(cur, "Occultist"));

        // Phantom: Vorhersage stimmt -> Ziel scheidet am Anfang seines Zuges aus
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        zweiter = nach(game, 1);
        ziel = nach(game, 2);
        setHand(cur, "Phantom", "Handmaid");
        setHand(ziel, "Princess");
        game.play(cur.getName(), "phantom", ziel.getName(), "princess");
        setHand(zweiter, "Handmaid", "Handmaid");
        game.play(zweiter.getName(), "handmaid", "", "");
        fehler = fehler + pruefe("Phantom: Fluch trifft", ziel.isEliminated());

        // Doppelganger: Verlierer (oder Gleichstand) scheidet aus
        game = neuesSpiel();
        cur = game.getCurrentPlayer();
        ziel = nach(game, 1);
        boolean gewinnt = cur.getDaysSinceDate() > ziel.getDaysSinceDate();
        setHand(cur, "Doppelganger", "Handmaid");
        setHand(ziel, "Priest");
        game.play(cur.getName(), "doppelganger", ziel.getName(), "");
        fehler = fehler + pruefe("Doppelganger-Vergleich", cur.isEliminated() == !gewinnt);
        return fehler;
    }

    /**
     * Prüft, ob ein Spieler eine Karte mit diesem Namen auf dem Ablagestapel hat.
     *
     * @param player der Spieler
     * @param name   Name der Karte
     * @return {@code true}, wenn die Karte auf dem Ablagestapel liegt
     */
    private static boolean hatAbgelegt(Player player, String name) {
        for (Card card : player.getDiscardPile()) {
            if (card.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Gibt das Ergebnis eines Checks aus.
     *
     * @param name Name des Checks
     * @param ok   {@code true}, wenn der Check bestanden ist
     * @return 0, wenn bestanden, sonst 1
     */
    private static int pruefe(String name, boolean ok) {
        if (ok) {
            return 0;
        }
        System.out.println("FEHLER: " + name);
        return 1;
    }
}
