package chat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

/**
 * der nachziehstapel
 * enthält beim Erstellen alle 32 Karten (16 Original + 16 neue)
 * kann gemischt werden
 * von hier ziehen die Spieler ihre Karten
 */
public class Deck {
    /** die Karten im Stapel, die letzte Karte in der Liste ist die Oberste */
    private ArrayList<Card> cards = new ArrayList<>();
    /** die namen aller kARTEN */
    private static final String[] NAMES = {"Guard", "Priest", "Baron", "Handmaid", "Prince", "King","Countess","Princess", "Phantom", "Occultist", "Mirror", "Black Mark", "Doppelganger"};

    /** erzeugt ein neues Deck mit allen Karten(noch nicht gemischt) */
    public Deck(){
        addCards("Guard", 1, 5);
        addCards("Priest", 2, 2);
        addCards("Baron", 3, 2);
        addCards("Handmaid", 4, 2);
        addCards("Prince", 5, 2);
        addCards("King", 6, 1);
        addCards("Countess", 7, 1);
        addCards("Princess", 8, 1);

        //neue Karten
        addCards("Phantom", 0, 3);
        addCards("Occultist", 3,3);
        addCards("Mirror", 4,4);
        addCards("Black Mark", 5,4);

        //Doppelganger: jede Karte bekommt einen zufälligen Wert von 0 bis 8
        Random zufall = new Random();
        cards.add(new Card("Doppelganger", zufall.nextInt(9)));
        cards.add(new Card("Doppelganger", zufall.nextInt(9)));
    }

    /** legt mehrere gleiche Karten ins Deck */
    private void addCards(String name, int value, int count){
        for(int i = 0; i < count ; i++){
            cards.add(new Card(name, value));
        }
    }
    /** prüft ob es eine Karte mit diesem Namen im Spiel gibt */
    public static boolean isCardName(String text){
        for (String name : NAMES){
            if(new Card(name, 0).matches(text)){
                return true;
            }
        }
        return false;
    }
    /** mischt die Karten */
    public void shuffle() {
        Collections.shuffle(cards);
    }
    /** zieht die oberste Karte vom Stapel */
    public Card draw() {
        if(cards.isEmpty()) {
            return null;
        }
        return cards.remove(cards.size() - 1);
    }
    /** prüft, ob das deck leer ist */
    public boolean isEmpty() {
        return cards.isEmpty();
    }
    /** gibt die Anzahl der Karten im Deck zurück */
    public int size() {
        return cards.size();
    }
}
