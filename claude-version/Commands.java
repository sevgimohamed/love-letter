package chat;

/**
 * Verarbeitet die Serverbefehle, die mit "/" beginnen.
 * <ul>
 *   <li>/create, /join, /start, /play, /hand, /score, /msg, /help</li>
 *   <li>speichert das eine Spiel, das auf dem Server läuft</li>
 *   <li>schickt bei Fehlern eine Meldung nur an den Absender</li>
 * </ul>
 */
public class Commands {

    /** Das Spiel auf dem Server ({@code null}, solange keins erzeugt wurde). */
    private static Game game = null;

    /**
     * Führt einen Befehl aus.
     * <ul>
     *   <li>{@code synchronized}: immer nur ein Befehl gleichzeitig</li>
     * </ul>
     *
     * @param client der Client, der den Befehl geschickt hat
     * @param line   die ganze Zeile, z. B. "/msg Bob Hallo"
     */
    public static synchronized void handle(ClientHandler client, String line) {
        // "/msg Bob Hallo" -> befehl = "msg", rest = "Bob Hallo"
        String text = line.substring(1).trim();
        String befehl = text;
        String rest = "";
        int leer = text.indexOf(" ");
        if (leer >= 0) {
            befehl = text.substring(0, leer);
            rest = text.substring(leer + 1).trim();
        }

        befehl = befehl.toLowerCase();
        if (befehl.equals("create")) {
            create(client);
        } else if (befehl.equals("join")) {
            join(client);
        } else if (befehl.equals("start")) {
            start(client);
        } else if (befehl.equals("play")) {
            play(client, rest);
        } else if (befehl.equals("hand")) {
            hand(client);
        } else if (befehl.equals("score")) {
            score(client);
        } else if (befehl.equals("msg")) {
            msg(client, rest);
        } else if (befehl.equals("help")) {
            help(client);
        } else {
            error(client, "Unbekannter Befehl. Mit /help siehst du alle Befehle.");
        }
    }

    /**
     * Schickt eine Fehlermeldung an einen Client.
     *
     * @param client der Client
     * @param text   was falsch war
     */
    private static void error(ClientHandler client, String text) {
        client.send("[Fehler] " + text);
    }

    /**
     * /create: Erzeugt ein Spiel, der Ersteller ist automatisch dabei.
     *
     * @param client der Client, der das Spiel erzeugt
     */
    private static void create(ClientHandler client) {
        if (game != null) {
            error(client, "Es gibt schon ein Spiel.");
            return;
        }
        game = new Game();
        game.addPlayer(new Player(client.getNickname()));
        Server.sendToAll("[Spiel] " + client.getNickname() + " hat ein Spiel erzeugt. Beitreten mit /join");
    }

    /**
     * /join: Tritt dem Spiel bei (nur, solange es nicht gestartet ist).
     *
     * @param client der Client, der beitreten will
     */
    private static void join(ClientHandler client) {
        String name = client.getNickname();
        if (game == null) {
            error(client, "Es gibt noch kein Spiel. Erzeuge eins mit /create.");
        } else if (game.isStarted()) {
            error(client, "Das Spiel hat schon begonnen.");
        } else if (game.findPlayer(name) != null) {
            error(client, "Du bist schon im Spiel.");
        } else if (game.isFull()) {
            error(client, "Das Spiel ist voll (maximal " + Game.MAX_PLAYERS + " Spieler).");
        } else {
            game.addPlayer(new Player(name));
            game.sendToPlayers("[Spiel] " + name + " ist dem Spiel beigetreten ("
                    + game.getPlayers().size() + " Spieler).");
        }
    }

    /**
     * /start: Startet das Spiel (wenn genug Spieler da sind).
     *
     * @param client der Client, der starten will
     */
    private static void start(ClientHandler client) {
        if (game == null) {
            error(client, "Es gibt noch kein Spiel. Erzeuge eins mit /create.");
        } else if (game.findPlayer(client.getNickname()) == null) {
            error(client, "Du bist nicht im Spiel. Tritt mit /join bei.");
        } else if (game.isStarted()) {
            error(client, "Das Spiel läuft schon.");
        } else if (game.getPlayers().size() < Game.MIN_PLAYERS) {
            error(client, "Zu wenig Spieler: mindestens " + Game.MIN_PLAYERS + " nötig.");
        } else {
            game.startGame();
        }
    }

    /**
     * Wird aufgerufen, wenn ein Client weg ist (bye oder Verbindung verloren).
     * <ul>
     *   <li>der Spieler verlässt das Spiel (siehe {@code Game.leave})</li>
     *   <li>ist das Spiel dadurch zu Ende oder leer, wird es gelöscht</li>
     * </ul>
     *
     * @param name Nickname des Clients, der gegangen ist
     */
    public static synchronized void playerLeft(String name) {
        if (game == null) {
            return;
        }
        boolean ended = game.leave(name);
        if (ended || game.isFinished() || game.getPlayers().isEmpty()) {
            game = null;
        }
    }

    /**
     * /play: Spielt eine Karte aus.
     * <ul>
     *   <li>Form: {@code /play Karte [Ziel] [geratene Karte]}</li>
     *   <li>Beispiele: {@code /play guard Bob priest}, {@code /play handmaid}</li>
     *   <li>ist das Spiel danach zu Ende, wird es gelöscht (man kann ein neues erzeugen)</li>
     * </ul>
     *
     * @param client der Spieler, der die Karte spielt
     * @param rest   der Rest der Zeile, also "Karte [Ziel] [geratene Karte]"
     */
    private static void play(ClientHandler client, String rest) {
        if (game == null) {
            error(client, "Es gibt noch kein Spiel.");
            return;
        }
        if (rest.equals("")) {
            error(client, "Benutzung: /play Karte [Ziel] [geratene Karte]");
            return;
        }
        String[] teile = rest.split("\\s+", 3);
        String karte = teile[0];
        String ziel = "";
        if (teile.length > 1) {
            ziel = teile[1];
        }
        String raten = "";
        if (teile.length > 2) {
            raten = teile[2];
        }
        String fehler = game.play(client.getNickname(), karte, ziel, raten);
        if (fehler != null) {
            error(client, fehler);
        }
        if (game.isFinished()) {
            game = null;
        }
    }

    /**
     * /hand: Zeigt dem Spieler seine Handkarten (geheim, nur ihm).
     *
     * @param client der Client, der seine Karten sehen will
     */
    private static void hand(ClientHandler client) {
        if (game == null) {
            error(client, "Es gibt noch kein Spiel.");
            return;
        }
        Player player = game.findPlayer(client.getNickname());
        if (player == null) {
            error(client, "Du bist nicht im Spiel.");
        } else {
            client.send("[Hand] Deine Karten: " + player.handToText());
        }
    }

    /**
     * /score: Zeigt den Punktestand an.
     *
     * @param client der Client, der den Score sehen will
     */
    private static void score(ClientHandler client) {
        if (game == null) {
            error(client, "Es gibt noch kein Spiel.");
        } else {
            client.send(game.scoreText());
        }
    }

    /**
     * /msg: Schickt eine Direktnachricht an einen Client.
     *
     * @param client der Absender
     * @param rest   der Rest der Zeile, also "Name Text"
     */
    private static void msg(ClientHandler client, String rest) {
        int leer = rest.indexOf(" ");
        if (leer < 0) {
            error(client, "Benutzung: /msg Name Text");
            return;
        }
        String ziel = rest.substring(0, leer);
        String nachricht = rest.substring(leer + 1).trim();
        boolean gefunden = Server.sendToName(ziel, "[Direkt von " + client.getNickname() + "] " + nachricht);
        if (gefunden) {
            client.send("[Direkt an " + ziel + "] " + nachricht);
        } else {
            error(client, "Es gibt keinen Client namens " + ziel + ".");
        }
    }

    /**
     * /help: Zeigt alle Befehle an.
     *
     * @param client der Client, der die Hilfe sehen will
     */
    private static void help(ClientHandler client) {
        client.send("[Hilfe] /create = Spiel erzeugen");
        client.send("[Hilfe] /join = dem Spiel beitreten");
        client.send("[Hilfe] /start = Spiel starten (mindestens 2 Spieler)");
        client.send("[Hilfe] /play Karte [Ziel] [geratene Karte] = Karte spielen, z. B. /play guard Bob priest");
        client.send("[Hilfe] /play doppelganger Ziel kopieren [Karte] = Doppelganger mit Kopieren (sonst ohne 'kopieren')");
        client.send("[Hilfe] /hand = deine Handkarten anzeigen");
        client.send("[Hilfe] /score = Tokens anzeigen");
        client.send("[Hilfe] /msg Name Text = Direktnachricht");
        client.send("[Hilfe] bye = Chat verlassen");
    }
}
