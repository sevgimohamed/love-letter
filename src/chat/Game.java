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
    public ArrayList<Player> getPlayers(){
        return players;
    }
    //prüft ob das Spiel schon gestartet wurde
    public boolean isStarted() {
        return started;
    }
    //prüft ob das Siel zu Ende ist
    public boolean isFinished(){
        return finished;
    }
    // prüft ob die höchste Spielerzahl erreicht ist
    public boolean isFull(){
        return players.size() >= MAX_PLAYERS;
    }
    // fügt einen Spieler hinzu
    public void addPlayer(Player player){
        players.add(player);
    }
    //sucht einen Spieler anhand seines Namens
    public Player findPlayer(String name){
        for(Player player : players){
            if(player.getName().equals(name)){
                return player;
            }
        }
        return null;
    }
    //gibt zurück wie viele Tokens man zum Gewinnen braucht
    public int tokensToWin(){
        if(players.size() == 2){
            return 7;
        }
        if(players.size() == 3) {
            return 5;
        }
        return 4;
    }
    // gibt den Punktestand als Text zurück
    public String scoreText(){
        String text = "[Score] Zum Sieg nötig: " + tokensToWin() + " Tokens. ";
        for(int i = 0; i < players.size(); i++){
            if(i > 0) {
                text = text + ", ";
            }
            text = text + players.get(i).getName() + " " + players.get(i).getTokens();
        }
        return text;
    }
    //gibt die Namen aller Spieler als Text zurück
    private String namesText() {
        String text = "";
        for(int i = 0; i < players.size(); i++) {
            if(i > 0) {
                text = text + ", ";
            }
            text = text + players.get(i).getName();
        }
        return text;
    }
    //schickt eine Nachricht an alle Spieler dieses Spiels
    public void sendToPlayers(String nachricht) {
        for(Player player : players) {
            Server.sendToName(player.getName(), nachricht);
        }
    }
    //startet eine Runde
    public void startRound(){
        started = true;
        deck = new Deck();
        deck.shuffle();
        removedCard = deck.draw();
        openCards.clear();
        if(players.size() == 2){
            for(int i = 0; i< 3; i++){
                openCards.add(deck.draw());
            }
            sendToPlayers("[Spiel] Offen aus dem Spiel genommen: " + openCards);
        }
        for(Player player : players){
            player.startNewRound();
            player.addCard(deck.draw());
            Server.sendToName(player.getName(), "[Hand] Deine Karte: " + player.handToText());

        }
        currentIndex = new Random().nextInt(players.size());
        sendToPlayers("[Spiel] Die Runde beginnt. Es spielen: " + namesText());
        startTurn();
    }
    //beginnt den Zug des aktuellen Spielers
    private void  startTurn(){
        Player player = players.get(currentIndex);
        player.addCard(deck.draw());
        sendToPlayers("[Spiel] " + player.getName() + " ist am Zug.");
        Server.sendToName(player.getName(), "[Hand] Deine Karten: " + player.handToText());
    }
}
