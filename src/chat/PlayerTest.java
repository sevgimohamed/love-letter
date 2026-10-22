package chat;

// kleiner Test für die Klasse Player
public class PlayerTest {
    // probiert die wichtigsten Methoden von Player aus
    public static void main(String[] args){
        Player anna = new Player("Anna");
        anna.addCard(new Card("Guard", 1));
        anna.addCard(new Card("Mirror", 4));
        System.out.println("Hand: " + anna.handToText());

        Card gefunden = anna.findCard("guard");
        System.out.println("Gefunden: " + gefunden);
        anna.playCard(gefunden);
        System.out.println("Hand: " + anna.handToText());
        System.out.println("Ablage: " + anna.getDiscardPile());
        System.out.println("Handwert: " + anna.getHandValue());

        anna.eliminate();
        System.out.println("Ausgeschieden: " + anna.isEliminated());
        System.out.println("Hand: "  + anna.handToText());
        System.out.println("Ablagesumme: " + anna.getDiscardSum());

        anna.addToken();
        System.out.println("Tokens: " + anna.getTokens());

        anna.startNewRound();
        System.out.println("Neue Runde, ausgeschieden: " + anna.isEliminated() + ", Ablage: " + anna.getDiscardPile() + ", Tokens: " + anna.getTokens());
        System.out.println("Karte nicht vorhanden: " + anna.findCard("King"));
    }
}
