package chat;

// eine einzelne Spielkarte
// hat einen Namen und einen Wert
// ändert sich nach dem Erzeugen nicht mehr
public class Card {
    // name der Karte
    private final String name;
    // Wert der karte
    private final int value;
    public Card(String name, int value) {
        this.name = name;
        this.value = value;
    }
    // gibt den Namen zurück
    public String getName(){
        return name;
    }
    // gibt den Wert zurück
    public int getValue() {
        return value;
    }
    // gibt die Karte zurück
    @Override
    public String toString(){
        return name + " (" + value + ") ";
    }
}
