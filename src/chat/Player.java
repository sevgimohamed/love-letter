package chat;

import java.util.ArrayList;

// ein spieler im Spiel
// hat einen Namen(der Nickname aus dem Chat)
// hat Handkarten und einen Ablagestapel
public class Player {
    //name des Spielers
    private final String name;
    // Karten auf der Hand
    private ArrayList<Card> hand = new ArrayList<>();
    // Karten, die der Spieler abgelegt hat
    private ArrayList<Card> discardPile = new ArrayList<>();
    // wenn der Spieler durch die Handmaid geschützt ist
    private boolean protectedByHandmaid = false;
    // wenn der Spieler in dieser Runde ausgeschlieden ist
    private boolean eliminated = false;
    // Anzahl der Tokens of Affection
    private int tokens = 0;
    //erzeugt einen Spieler
    public Player(String name){
        this.name = name;
    }
    // gibt den Namen zurück
    public String getName(){
        return name;
    }
    // gibt die Handkarten zurück
    public ArrayList<Card> getHand() {
        return hand;
    }
    // gibt den Ablagestapel zurück
    public ArrayList<Card> getDiscardPile() {
        return discardPile;
    }
    // nimmt eine Karte auf die Hand
    public void addCard(Card card){
        hand.add(card);
    }
    //legt eine Karte von der Hand auf den Ablagestapel
    public void playCard(Card card){
        hand.remove(card);
        discardPile.add(card);
    }
    // sucht eine Karte auf der Hand anhand ihres Namens
    public Card findCard(String cardName){
        for(Card card : hand) {
            if(card.getName().equalsIgnoreCase(cardName.trim()))
            {
                return card;
            }
        }
        return null;
    }
    //gibt den Wert der Handkarte zurück
    public int getHandValue(){
        if(hand.isEmpty()) {
            return 0;
        }
        return hand.get(0).getValue();
    }
    //zählt die Werte aller abgelegten Karten zusammen
    public int getDiscardSum() {
        int sum = 0;
        for(Card card : discardPile){
            sum = sum + card.getValue();
        }
        return sum;
    }
    // gibt die Handkarten als Text zurück
    public String handToText(){
        if(hand.isEmpty()) {
            return "(keine Karten)";
        }
        String text = "";
        for(int i = 0; i < hand.size(); i++){
            if(i > 0){
                text = text + ", ";
            }
            text = text + hand.get(i);
        }
        return text;
    }
    // prüft ob der Spieler geschützt ist
    public boolean isProtected() {
        return protectedByHandmaid;
    }
    // schlatet den Schitz der Handmaid ein oder aus
    public void setProtected(boolean value){
        protectedByHandmaid = value;
    }
    // prüft ob der Spieler ausgeschieden ist
    public boolean isEliminated(){
        return eliminated;
    }
    // lässt den Spieler ausscheiden
    public void eliminate(){
        eliminated = true;
        discardPile.addAll(hand);
        hand.clear();
    }
    // gibt die Anzahl der Tokens zurück
    public int getTokens(){
        return tokens;
    }
    public void addToken(){
        tokens = tokens + 1;
    }
    //setzt den Spieler für eine neue Runde zurück
    public void startNewRound(){
        hand.clear();
        discardPile.clear();
        protectedByHandmaid = false;
        eliminated = false;
    }

}