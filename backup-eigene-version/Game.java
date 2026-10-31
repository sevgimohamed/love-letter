package chat;

//ein Spieler Love Letter
// kennt alle Spieler, das Deck und ob das Spiel schon läuft
// bereitet eine Runde vor(mischen und Karten austeilen)
// schikct Spielereignisse an die Spieler

import java.util.ArrayList;
import java.util.Random;

public class Game {
    // kleinste erlaubte Spielerzahl
    public static final int MIN_PLAYERS = 2;
    // größte erlaubte Spielerzahl
    public static final int MAX_PLAYERS = 4;
    // alle Spieler in der Reihenfolge, in der sie beigetreten sind
    private ArrayList<Player> players = new ArrayList<>();
    // offen aus dem Spiel genommene Kkarten
    private ArrayList<Card> openCards = new ArrayList<>();
    //der nachziehstapel der aktuellen Rund
    private Deck deck;
    // die Karte die verdeckt aus dem Spiel genommen wurde
    private Card removedCard;
    // sobald das Spiel gestartet wurde
    private boolean started = false;
    //wenn jemand gewonnen hat
    private boolean finished = false;
    // posiiton des Spielers in der Liste der gerade am Zug ist
    private int currentIndex = 0;

    // gibt alle Spieler zurück
    public ArrayList<Player> getPlayers() {
        return players;
    }

    //prüft ob das Spiel schon gestartet wurde
    public boolean isStarted() {
        return started;
    }

    //prüft ob das Siel zu Ende ist
    public boolean isFinished() {
        return finished;
    }

    // prüft ob die höchste Spielerzahl erreicht ist
    public boolean isFull() {
        return players.size() >= MAX_PLAYERS;
    }

    // fügt einen Spieler hinzu
    public void addPlayer(Player player) {
        players.add(player);
    }

    //sucht einen Spieler anhand seines Namens
    public Player findPlayer(String name) {
        for (Player player : players) {
            if (player.getName().equals(name)) {
                return player;
            }
        }
        return null;
    }

    //gibt den Spieler zurück der gerade am Zug ist
    public Player getCurrentPlayer() {
        return players.get(currentIndex);
    }

    //gibt zurück wie viele Tokens man zum Gewinnen braucht
    public int tokensToWin() {
        if (players.size() == 2) {
            return 7;
        }
        if (players.size() == 3) {
            return 5;
        }
        return 4;
    }

    // gibt den Punktestand als Text zurück
    public String scoreText() {
        String text = "[Score] Zum Sieg nötig: " + tokensToWin() + " Tokens. ";
        for (int i = 0; i < players.size(); i++) {
            if (i > 0) {
                text = text + ", ";
            }
            text = text + players.get(i).getName() + " " + players.get(i).getTokens();
        }
        return text;
    }

    //gibt die Namen aller Spieler als Text zurück
    private String namesText() {
        String text = "";
        for (int i = 0; i < players.size(); i++) {
            if (i > 0) {
                text = text + ", ";
            }
            text = text + players.get(i).getName();
        }
        return text;
    }

    //schickt eine Nachricht an alle Spieler dieses Spiels
    public void sendToPlayers(String nachricht) {
        for (Player player : players) {
            Server.sendToName(player.getName(), nachricht);
        }
    }

    //schickt einem Spieler sein Handkarten(geheim)
    private void sendHand(Player player) {
        Server.sendToName(player.getName(), "[Hand] Deine Karten: " + player.handToText());
    }

    //gibt die Handkarten aller Spieler, die noch dabei sind als Text zurück
    private String handsText() {
        String text = "";
        for (Player player : players) {
            if (!player.isEliminated()) {
                if (!text.equals("")) {
                    text = text + ", ";
                }
                text = text + player.getName() + ": " + player.handToText();
            }
        }
        return text;
    }

    //startet das Spiel mit der ersten Runde
    public void startGame() {
        started = true;
        currentIndex = new Random().nextInt(players.size());
        startRound();
    }

    //startet eine Runde
    private void startRound() {
        started = true;
        deck = new Deck();
        deck.shuffle();
        removedCard = deck.draw();
        openCards.clear();
        if (players.size() == 2) {
            for (int i = 0; i < 3; i++) {
                openCards.add(deck.draw());
            }
            sendToPlayers("[Spiel] Offen aus dem Spiel genommen: " + openCards);
        }
        for (Player player : players) {
            player.startNewRound();
            player.addCard(deck.draw());
            Server.sendToName(player.getName(), "[Hand] Deine Karte: " + player.handToText());

        }
        currentIndex = new Random().nextInt(players.size());
        sendToPlayers("[Spiel] Die Runde beginnt. Es spielen: " + namesText());
        startTurn();
    }

    //beginnt den Zug des aktuellen Spielers, beendet zusätzlich den Handmaid Schutz des Spielrs
    private void startTurn() {
        Player player = players.get(currentIndex);
        player.addCard(deck.draw());
        sendToPlayers("[Spiel] " + player.getName() + " ist am Zug.");
        Server.sendToName(player.getName(), "[Hand] Deine Karten: " + player.handToText());
    }

    // spielt eine Karte aus, die Hauptmethode für einen Zug
    public String play(String name, String cardName, String targetName, String guessName) {
        Player player = findPlayer(name);
        if (player == null) {
            return "Du bist nicht im Spiel.";
        }
        if (!started) {
            return "Das Spiel wurde noch nicht gestartet.";
        }
        if (player != getCurrentPlayer()) {
            return "Du bist nicht am Zug. " + getCurrentPlayer().getName() + " ist dran.";
        }
        Card card = player.findCard(cardName);
        if (card == null) {
            return "Du hast keine Karte " + cardName + ". Deine Karten: " + player.handToText();
        }
        String error = checkPlay(player, card, targetName, guessName);
        if (error != null) {
            return error;
        }
        Player target = null;
        if (mustChooseTarget(player, card)) {
            target = findPlayer(targetName);
        }
        player.playCard(card);
        String text = "[Spiel] " + player.getName() + " spielt " + card;
        if (target != null) {
            text = text + " gegen " + target.getName();
        }
        sendToPlayers(text + ".");
        applyEffect(player, card, target, guessName);
        //endTurn();
        return null;
    }

    // prüft ob die Karte gespielt werden darf(Countess regel, ziel, schutz und selbstwahl)
    private String checkPlay(Player player, Card card, String targetName, String guessName) {
        //Countess Regel
        boolean hasCountess = player.findCard("Countess") != null;
        boolean hatKingOderPrince = player.findCard("King") != null || player.findCard("Prince") != null;
        if (hasCountess && hatKingOderPrince && !card.getName().equals("Countess")) {
            return "Du musst die Countess spielen, weil du Kind oder Prince hast.";
        }
        if (!mustChooseTarget(player, card)) {
            return null;
        }
        if (targetName.equals("")) {
            return "Diese Karte braucht ein Ziel: /play " + card.getName().toLowerCase() + " Name";
        }
        Player target = findPlayer(targetName);
        if (target == null) {
            return "Es gibt keinen Spieler " + targetName + " im Spiel.";
        }
        if (target.isEliminated()) {
            return target.getName() + " ist schon ausgeschieden.";
        }
        if (target == player && !card.getName().equals("Prince")) {
            return "Du kannst dich nicht selbst als Ziel wählen.";
        }
        if (target != player && target.isProtected()) {
            return target.getName() + " ist durch die Handmaid geschützt.";
        }
        if (card.getName().equals("Guard")) {
            return checkGuess(guessName);
        }
        return null;
    }

    //prüft die Karte die der Guard raten soll
    private String checkGuess(String guessName) {
        if (guessName.equals("")) {
            return "Du musst eine Karte raten: /play guard Kartenname";
        }
        if (!Deck.isCardName(guessName)) {
            return "Die Karte " + guessName + " gibt es nicht.";
        }
        if (guessName.equalsIgnoreCase("guard")) {
            return "Du darfst nicht Guard raten.";
        }
        return null;
    }

    //prüft ob die Karte ein Ziel braucht
    private boolean needsTarget(Card card) {
        String name = card.getName();
        return name.equals("Guard") || name.equals("Priest") || name.equals("Baron") || name.equals("Prince") || name.equals("King");
    }

    //prüft ob es einen anderen Spieler gibt dass man wählen darf
    private boolean hasValidTarget(Player player) {
        for (Player other : players) {
            if (other != player && !other.isEliminated() && !other.isProtected()) {
                return true;
            }
        }
        return false;
    }

    //prüft ob der Sieler für diese Karte ein Ziel angeben muss
    private boolean mustChooseTarget(Player player, Card card) {
        if (!needsTarget(card)) {
            return false;
        }
        return card.getName().equals("Prince") || hasValidTarget(player);
    }

    // führt den Effekt einer Karte aus
    private void applyEffect(Player player, Card card, Player target, String guessName) {
        String name = card.getName();
        if (needsTarget(card) && target == null) {
            sendToPlayers("[Spiel] Niemand kann gewählt werden, die Karte hat keine Wirkung.");
        } else if (name.equals("Guard")) {
            guard(player, target, guessName);
        } else if (name.equals("Priest")) {
            priest(player, target);
        } else if (name.equals("Baron")) {
            baron(player, target);
        } else if (name.equals("Handmaid")) {
            handmaid(player);
        } else if (name.equals("Prince")) {
            prince(target);
        } else if (name.equals("King")) {
            king(player, target);
        } else if (name.equals("Princess")) {
            sendToPlayers("[Spiel] " + player.getName() + " hat die Princess angelegt.");
            eliminate(player);
        } else if (name.equals("Countess")) {
            sendToPlayers("[Spiel] Die Countess hat keine Wirkung.");
        } else {
            sendToPlayers("[Spiel] Die Countess hat keine Wirkung.");
        }
    }

    //guard raät die Handkarte als Ziel, bei einem Treffer scheidet das Ziel aus
    private void guard(Player player, Player target, String guessName) {
        Card theirs = target.getHand().get(0);
        if (theirs.matches(guessName)) {
            sendToPlayers("[Spiel] " + player.getName() + " rät " + guessName + " bei" + target.getName() + ": Treffer!");
            eliminate(target);
        } else {
            sendToPlayers("[Spiel] " + player.getName() + " rät " + guessName + " bei " + target.getName() + ": falsch.");
        }
    }

    //priest, der spieler sieht die Hnadkarte des ziels
    private void priest(Player player, Player target) {
        Server.sendToName(player.getName(), "[Info] " + target.getName() + " hat: " + target.handToText());
    }

    //baronm, beide vergleichen ihre Handkarten, wer weniger hat, scheidet aus
    private void baron(Player player, Player target) {
        Server.sendToName(player.getName(), "[Info] " + target.getName() + " hat: " + target.handToText());
        Server.sendToName(target.getName(), "[Info] " + player.getName() + " hat:" + player.handToText());
        int mine = player.getHandValue();
        int theirs = target.getHandValue();
        if (mine > theirs) {
            sendToPlayers("[Spiel] Baron: " + target.getName() + " verliert den Vergleich.");
            eliminate(target);
        } else if (mine < theirs) {
            sendToPlayers("[Spiel] Baron: " + player.getName() + " verliert den Vergleich.");
            eliminate(player);
        } else {
            sendToPlayers("[Spiel] Baron: Gleichstand, nichts passiert.");
        }
    }

    //Handmaid,d er Spieler ist bis zu seinem nächstenZug geschützt
    private void handmaid(Player player) {
        player.setProtected(true);
        sendToPlayers("[Spiel] " + player.getName() + " ist bis zum nächsten eigenen Zug geschützt.");
    }

    //prince, das Ziel legt seine Handkarte ab und zieht eine neue
    private void prince(Player target) {
        Card dropped = target.getHand().get(0);
        target.playCard(dropped);
        sendToPlayers("[Spiel] " + target.getName() + " legt " + dropped + " ab.");
        if (dropped.getName().equals("Princess")) {
            eliminate(target);
            return;
        }
        Card neu = deck.draw();
        if (neu == null) {
            neu = removedCard;
        }
        target.addCard(neu);
        sendHand(target);
    }
    //King, der spieler tauscht seine Handkarte mit dem Ziel
    private void king(Player player, Player target) {
        Card mine = player.getHand().get(0);
        Card theirs = target.getHand().get(0);
        player.getHand().clear();
        target.getHand().clear();
        player.addCard(theirs);
        target.addCard(mine);
        sendToPlayers("[Spiel]" + player.getName() + " und " + target.getName() + " tauschen ihre Karten.");
        sendHand(player);
        sendHand(target);
    }
    //lässt einen Spieler ausscheiden und sagt es allen
    private void eliminate(Player player){
        player.eliminate();
        sendToPlayers("[Spiel] " + player.getName() + " scheidet aus. Abgelegt: " + player.getDiscardPile());
    }
    //beendet den Zug
    private void endTurn(){
        if(countActivePlayers() <= 1 || deck.isEmpty()) {
            endRound();
        } else {
            nextPlayer();
            startTurn();
        }
    }
    //zählt die Spieler, dienoch nicht ausgeschiedem sind
    private int countActivePlayers(){
        int count = 0;
        for(Player player : players){
            if(!player.isEliminated()) {
                count = count + 1;
            }
        }
        return count;
    }
    //setzt auf den nächsten Spieler, der noch nicht ausgeschieden ist
    private void nextPlayer(){
        currentIndex = (currentIndex +1) % players.size();
        while (players.get(currentIndex).isEliminated()){
            currentIndex = (currentIndex + 1) % players.size();
        }
    }
    //beendet die runde, gewinner bekommt einen token, hat jemand genug tokens ist das spiel zu ende sonst beginnt die nächste runde, der gewinner fängt an
    private void endRound(){
        sendToPlayers("[Spiel] Rundenende. Handkarten: " + handsText());
        ArrayList<Player> winners = findWinners();
        boolean gameWon = false;
        for(Player winner : winners) {
            winner.addToken();
            sendToPlayers("[Spiel] "+ winner.getName() + " gewinnt die Runde bekommt einen Token.");
            if(winner.getTokens() >= tokensToWin()) {
                gameWon = true;
                sendToPlayers("[Spiel] " + winner.getName() + " gewinnt das Spiel!");
            }
        }
        sendToPlayers(scoreText());
        if(gameWon) {
            finished = true;
        } else {
            if(!winners.isEmpty()){
                currentIndex = players.indexOf(winners.get(0));
            }
            startRound();
        }
    }
    //sucht die Gewinner der Runde
    //wer die höchste Handkarte hat gewinnt, bei gleichstand zählt die summe der abgelegten Karten, ist es dann immer noch gleich gewinnen alle
    private ArrayList<Player> findWinners(){
        int bestValue = -1;
        for(Player player : players){
            if(!player.isEliminated() && player.getHandValue() > bestValue){
                bestValue = player.getHandValue();
            }
        }
        int bestSum = -1;
        for(Player player : players){
            if(!player.isEliminated() && player.getHandValue() == bestValue && player.getDiscardSum() > bestSum){
                bestSum = player.getDiscardSum();
            }
        }
        ArrayList<Player> winners = new ArrayList<>();
        for(Player player : players){
            if (!player.isEliminated() && player.getHandValue() == bestValue && player.getDiscardSum() == bestSum){
                winners.add(player);
            }
        }
        return winners;
    }

}
