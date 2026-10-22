package chat;

// kleiner test für Karten und deck
public class DeckTest {
    //erzeugt ein, mischt es und zieht ein paar karten
    public static void main(String[] args){
        Deck deck = new Deck();
        System.out.println("Karten im Deck: " + deck.size());
        deck.shuffle();
        for(int i = 0; i < 5; i++){
            System.out.println("Gezogen: " + deck.draw());
        }
        System.out.println("Karten übring: "+ deck.size());
    }
}
