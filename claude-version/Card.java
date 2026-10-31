package chat;

/**
 * Eine einzelne Spielkarte.
 * <ul>
 *   <li>hat einen Namen (z. B. "Guard") und einen Wert (z. B. 1)</li>
 *   <li>ändert sich nach dem Erzeugen nicht mehr</li>
 * </ul>
 */
public class Card {

    /** Name der Karte, z. B. "Guard". */
    private final String name;

    /** Wert der Karte, z. B. 1. */
    private final int value;

    /**
     * Erzeugt eine Karte.
     *
     * @param name  Name der Karte
     * @param value Wert der Karte
     */
    public Card(String name, int value) {
        this.name = name;
        this.value = value;
    }

    /**
     * Gibt den Namen zurück.
     *
     * @return Name der Karte
     */
    public String getName() {
        return name;
    }

    /**
     * Gibt den Wert zurück.
     *
     * @return Wert der Karte
     */
    public int getValue() {
        return value;
    }

    /**
     * Prüft, ob ein eingegebener Text zum Namen der Karte passt.
     * <ul>
     *   <li>Groß-/Kleinschreibung egal</li>
     *   <li>Leerzeichen werden ignoriert ("blackmark" passt zu "Black Mark")</li>
     * </ul>
     *
     * @param text eingegebener Name
     * @return {@code true}, wenn der Name passt
     */
    public boolean matches(String text) {
        return name.replace(" ", "").equalsIgnoreCase(text.replace(" ", ""));
    }

    /**
     * Gibt die Karte als Text zurück, z. B. "Guard (1)".
     *
     * @return Name und Wert
     */
    @Override
    public String toString() {
        return name + " (" + value + ")";
    }
}
