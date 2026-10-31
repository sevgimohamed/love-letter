package chat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

/**
 * Der Nachziehstapel.
 * <ul>
 *   <li>enthält beim Erstellen alle 32 Karten (16 Original + 16 neue)</li>
 *   <li>kann gemischt werden</li>
 *   <li>von hier ziehen die Spieler ihre Karten</li>
 * </ul>
 */
public class Deck {

    /** Die Namen aller Karten, die es im Spiel gibt. */
    private static final String[] NAMES = {"Guard", "Priest", "Baron", "Handmaid", "Prince", "King",
            "Countess", "Princess", "Phantom", "Occultist", "Mirror", "Black Mark", "Doppelganger"};

    /** Die Karten im Stapel. Die letzte Karte in der Liste ist die oberste. */
    private ArrayList<Card> cards = new ArrayList<>();

    /**
     * Erzeugt ein neues Deck mit allen Karten (noch nicht gemischt).
     */
    public Deck() {
        // Originalkarten
        addCards("Guard", 1, 5);
        addCards("Priest", 2, 2);
        addCards("Baron", 3, 2);
        addCards("Handmaid", 4, 2);
        addCards("Prince", 5, 2);
        addCards("King", 6, 1);
        addCards("Countess", 7, 1);
        addCards("Princess", 8, 1);

        // neue Karten (Übungsblatt 2a)
        addCards("Phantom", 0, 3);
        addCards("Occultist", 3, 3);
        addCards("Mirror", 4, 4);
        addCards("Black Mark", 5, 4);

        // Doppelganger: jede Karte bekommt einen zufälligen Wert von 0 bis 8
        Random zufall = new Random();
        cards.add(new Card("Doppelganger", zufall.nextInt(9)));
        cards.add(new Card("Doppelganger", zufall.nextInt(9)));
    }

    /**
     * Legt mehrere gleiche Karten ins Deck.
     *
     * @param name  Name der Karte
     * @param value Wert der Karte
     * @param count wie oft die Karte vorkommt
     */
    private void addCards(String name, int value, int count) {
        for (int i = 0; i < count; i++) {
            cards.add(new Card(name, value));
        }
    }

    /**
     * Prüft, ob es eine Karte mit diesem Namen im Spiel gibt.
     *
     * @param text eingegebener Name, z. B. "priest" oder "blackmark"
     * @return {@code true}, wenn es die Karte gibt
     */
    public static boolean isCardName(String text) {
        for (String name : NAMES) {
            if (new Card(name, 0).matches(text)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Mischt die Karten.
     */
    public void shuffle() {
        Collections.shuffle(cards);
    }

    /**
     * Zieht die oberste Karte vom Stapel.
     *
     * @return die gezogene Karte, oder {@code null}, wenn das Deck leer ist
     */
    public Card draw() {
        if (cards.isEmpty()) {
            return null;
        }
        return cards.remove(cards.size() - 1);
    }

    /**
     * Prüft, ob das Deck leer ist.
     *
     * @return {@code true}, wenn keine Karte mehr da ist
     */
    public boolean isEmpty() {
        return cards.isEmpty();
    }

    /**
     * Gibt die Anzahl der Karten im Deck zurück.
     *
     * @return Anzahl der Karten
     */
    public int size() {
        return cards.size();
    }
}
