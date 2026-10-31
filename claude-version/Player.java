package chat;

import java.util.ArrayList;
import java.util.Random;

/**
 * Ein Spieler im Spiel.
 * <ul>
 *   <li>hat einen Namen (der Nickname aus dem Chat)</li>
 *   <li>hat Handkarten und einen Ablagestapel</li>
 *   <li>merkt sich: geschützt, ausgeschieden und Anzahl der Tokens</li>
 *   <li>merkt sich für die neuen Karten: Mirror aktiv, Phantom-Fluch, Tage seit dem letzten Date</li>
 * </ul>
 */
public class Player {

    /** Name des Spielers. */
    private final String name;

    /** Karten auf der Hand. */
    private ArrayList<Card> hand = new ArrayList<>();

    /** Karten, die der Spieler abgelegt hat. */
    private ArrayList<Card> discardPile = new ArrayList<>();

    /** {@code true}, wenn der Spieler durch die Handmaid geschützt ist. */
    private boolean protectedByHandmaid = false;

    /** {@code true}, wenn der Spieler in dieser Runde ausgeschieden ist. */
    private boolean eliminated = false;

    /** Anzahl der Tokens of Affection (gewonnene Runden). */
    private int tokens = 0;

    /** {@code true}, wenn der nächste Karteneffekt auf den Spieler zurückgeworfen wird (Mirror). */
    private boolean mirrorActive = false;

    /** Die geheime Vorhersage des Phantoms, oder {@code null}, wenn der Spieler nicht verflucht ist. */
    private String curse = null;

    /** Tage seit dem letzten Date (zufällig von 0 bis 30, für den Doppelganger). */
    private final int daysSinceDate;

    /**
     * Erzeugt einen Spieler.
     *
     * @param name Name des Spielers
     */
    public Player(String name) {
        this.name = name;
        this.daysSinceDate = new Random().nextInt(31);
    }

    /**
     * Gibt den Namen zurück.
     *
     * @return Name des Spielers
     */
    public String getName() {
        return name;
    }

    /**
     * Gibt die Handkarten zurück.
     *
     * @return Liste der Handkarten
     */
    public ArrayList<Card> getHand() {
        return hand;
    }

    /**
     * Gibt den Ablagestapel zurück.
     *
     * @return Liste der abgelegten Karten
     */
    public ArrayList<Card> getDiscardPile() {
        return discardPile;
    }

    /**
     * Nimmt eine Karte auf die Hand.
     *
     * @param card die Karte
     */
    public void addCard(Card card) {
        hand.add(card);
    }

    /**
     * Legt eine Karte von der Hand auf den Ablagestapel.
     *
     * @param card die Karte, die gespielt wird
     */
    public void playCard(Card card) {
        hand.remove(card);
        discardPile.add(card);
    }

    /**
     * Sucht eine Karte auf der Hand anhand ihres Namens.
     * <ul>
     *   <li>Groß-/Kleinschreibung und Leerzeichen egal</li>
     * </ul>
     *
     * @param cardName Name der Karte, z. B. "guard" oder "blackmark"
     * @return die Karte, oder {@code null}, wenn der Spieler sie nicht hat
     */
    public Card findCard(String cardName) {
        for (Card card : hand) {
            if (card.matches(cardName.trim())) {
                return card;
            }
        }
        return null;
    }

    /**
     * Gibt den Wert der Handkarte zurück.
     * <ul>
     *   <li>leere Hand zählt als 0</li>
     * </ul>
     *
     * @return Wert der Handkarte
     */
    public int getHandValue() {
        if (hand.isEmpty()) {
            return 0;
        }
        return hand.get(0).getValue();
    }

    /**
     * Zählt die Werte aller abgelegten Karten zusammen (wird bei Gleichstand gebraucht).
     *
     * @return Summe der Werte im Ablagestapel
     */
    public int getDiscardSum() {
        int sum = 0;
        for (Card card : discardPile) {
            sum = sum + card.getValue();
        }
        return sum;
    }

    /**
     * Gibt die Handkarten als Text zurück, z. B. "Guard (1), Mirror (4)".
     *
     * @return Handkarten als Text
     */
    public String handToText() {
        if (hand.isEmpty()) {
            return "(keine Karten)";
        }
        String text = "";
        for (int i = 0; i < hand.size(); i++) {
            if (i > 0) {
                text = text + ", ";
            }
            text = text + hand.get(i);
        }
        return text;
    }

    /**
     * Prüft, ob der Spieler geschützt ist.
     *
     * @return {@code true}, wenn geschützt
     */
    public boolean isProtected() {
        return protectedByHandmaid;
    }

    /**
     * Schaltet den Schutz der Handmaid ein oder aus.
     *
     * @param value {@code true} = geschützt
     */
    public void setProtected(boolean value) {
        protectedByHandmaid = value;
    }

    /**
     * Prüft, ob der Spieler ausgeschieden ist.
     *
     * @return {@code true}, wenn ausgeschieden
     */
    public boolean isEliminated() {
        return eliminated;
    }

    /**
     * Lässt den Spieler ausscheiden.
     * <ul>
     *   <li>alle Handkarten wandern auf den Ablagestapel</li>
     * </ul>
     */
    public void eliminate() {
        eliminated = true;
        discardHand();
    }

    /**
     * Legt alle Handkarten auf den Ablagestapel.
     */
    public void discardHand() {
        discardPile.addAll(hand);
        hand.clear();
    }

    /**
     * Prüft, ob der Mirror aktiv ist.
     *
     * @return {@code true}, wenn der nächste Karteneffekt zurückgeworfen wird
     */
    public boolean isMirrorActive() {
        return mirrorActive;
    }

    /**
     * Schaltet den Mirror an oder aus.
     *
     * @param value {@code true} = aktiv
     */
    public void setMirrorActive(boolean value) {
        mirrorActive = value;
    }

    /**
     * Gibt die Vorhersage des Phantom-Fluchs zurück.
     *
     * @return Kartenname, oder {@code null}, wenn kein Fluch auf dem Spieler liegt
     */
    public String getCurse() {
        return curse;
    }

    /**
     * Legt den Phantom-Fluch auf den Spieler (oder entfernt ihn mit {@code null}).
     *
     * @param value Kartenname der Vorhersage
     */
    public void setCurse(String value) {
        curse = value;
    }

    /**
     * Gibt die Tage seit dem letzten Date zurück.
     *
     * @return Anzahl der Tage
     */
    public int getDaysSinceDate() {
        return daysSinceDate;
    }

    /**
     * Gibt die Anzahl der Tokens zurück.
     *
     * @return Anzahl der Tokens
     */
    public int getTokens() {
        return tokens;
    }

    /**
     * Gibt dem Spieler einen Token (er hat die Runde gewonnen).
     */
    public void addToken() {
        tokens = tokens + 1;
    }

    /**
     * Setzt den Spieler für eine neue Runde zurück.
     * <ul>
     *   <li>Hand und Ablagestapel leeren</li>
     *   <li>Schutz, Mirror, Fluch und Ausscheiden zurücksetzen</li>
     *   <li>Tokens bleiben erhalten</li>
     * </ul>
     */
    public void startNewRound() {
        hand.clear();
        discardPile.clear();
        protectedByHandmaid = false;
        eliminated = false;
        mirrorActive = false;
        curse = null;
    }
}
