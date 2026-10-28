package chat;

//verarbeitet die Serverbefehle, die mit "/" beginnen

public class Commands {
    private static Game game;
    //führt einen Befehl aus
    public static synchronized void handle(ClientHandler client, String line){
        String text = line.substring(1).trim();
        String befehl = text;
        String rest = "";
        int leer= text.indexOf(" ");
        if(leer >= 0){
            befehl = text.substring(0, leer);
            rest = text.substring(leer + 1).trim();
        }
        befehl = befehl.toLowerCase();
        if(befehl.equals("create")){
            create(client);
        }
        else if(befehl.equals("join")){
            join(client);
        }
        else if(befehl.equals("start")){
            start(client);
        }
        else if(befehl.equals("score")){
            score(client);
        }
        else if(befehl.equals("msg")){
            msg(client, rest);
        }
        else if(befehl.equals("help")){
            help(client);
        }
        else {
            error(client, "Unbekannter Befehl. Mit /help siehst du alle Befehle.");
        }
    }
    // schickt eine Fehlermeldung an einen Client
    private static void error(ClientHandler client, String text){
        client.send("[Fehler] " + text);
    }
    //erzeugt ein Spiel, der Ersteller ist automatisch dabei
    private static void create(ClientHandler client){
        if(game != null) {
            error(client, "Es gibt schon ein Spiel.");
            return;
        }
        game = new Game();
        game.addPlayer(new Player(client.getNickname()));
        Server.sendToAll("[Spiel] "+ client.getNickname() + " hat ein Spiel erzeugt. Betreten mit /join");
    }
    //join: Tritt dem Spiel bei (nur, solange es nicht gestarted ist)
    private static void join(ClientHandler client){
        String name = client.getNickname();
        if(game == null) {
            error(client, "Es gibt noch kein Spiel. Erzeuge eins mit /create.");
        }else if(game.isStarted()){
            error(client, "Das Spiel hat schon begonnen.");
        }else if(game.findPlayer(name) != null) {
            error(client, "Du bist schon im Spiel.");
        }else if(game.isFull()) {
            error(client, "Das Spiel ist voll (maximal " + Game.MAX_PLAYERS + " Spieler).");
        }else{
            game.addPlayer(new Player(name));
            game.sendToPlayers("[Spiel] " + name + " ist dem Spiel beigetreten (" + game.getPlayers().size() + " Spieler).");
        }
    }
    //startet das Spiel(wenn genug Spieler da sind)
    private static void start(ClientHandler client){
        if(game == null){
            error(client, "Es gibt noch kein Spiel. Erzeuge eins mit /create.");
        } else if (game.findPlayer(client.getNickname()) == null) {
            error(client, "Du bist nicht im Spiel. Tritt mit /join bei.");
        }else if(game.isStarted()){
            error(client, "Das Spiel läuft schon.");
        }else if(game.getPlayers().size() < Game.MIN_PLAYERS) {
            error(client, "Zu wenig Spieler: mindenstens " + Game.MIN_PLAYERS + " notig.");
        } else {
            game.startRound();
        }
    }
    // zeigt den Punktestand an
    private static void score(ClientHandler client) {
        if(game == null) {
            error(client, "Es gibt noch kein Spiel.");
        } else {
            client.send(game.scoreText());
        }
    }
    //schickt eine Direktnachricht an einen Client
    private static void msg(ClientHandler client, String rest){
        int leer = rest.indexOf(" ");
        if(leer < 0){
            error(client, "Benutzung: /msg Name Text");
            return;
        }
        String ziel = rest.substring(0, leer);
        String nachricht = rest.substring(leer + 1).trim();
        boolean gefunden = Server.sendToName(ziel, "[Direkt von " + client.getNickname() + "] " + nachricht);
        if(gefunden){
            client.send("[Direkt an " + ziel + "] " + nachricht);
        } else {
            error(client, "Es gibt keinen Client namens " + ziel + ".");
        }
    }
    //zeigt alle Befehle an
    private static void help(ClientHandler client){
        client.send("[Hilfe] /create = Spiel erzeugen");
        client.send("[Hilfe] /join = dem Spiel beitreten");
        client.send("[Hilfe] /start = Spiel starten (mindestens 2 Spieler)");
        client.send("[Hilfe] /score = Tokens anzeigen");
        client.send("[Hilfe] /msg Name Text = Direktnachricht");
        client.send("[Hilfe] bye = Chat verlassen");
    }
}
