package chat;

import java.util.ArrayList;
import java.util.Random;

public class Game {
    public static final int MIN_PLAYERS = 2;

    public static final int MAX_PLAYERS = 4;

    private ArrayList<Player> players = new ArrayList<>();

    private ArrayList<Card> openCards = new ArrayList<>();

    private Deck deck;

    private Card removedCard;

    private boolean started = false;

    private boolean finished = false;

    private int currentIndex = 0;

    private ArrayList<Card> occultists = new ArrayList<>();

    private ArrayList<Player> occultistOwners = new ArrayList<>();

    private int startCount = 0;

    private Player revived = null;

    private Player markOwner = null;

    private Player markedPlayer = null;

    private boolean markHit = false;

    public ArrayList<Player> getPlayers() {
        return players;
    }

    public boolean isStarted() {
        return started;
    }

    public boolean isFinished() {
        return finished;
    }

    public boolean isFull() {
        return players.size() >= MAX_PLAYERS;
    }

    public void addPlayer(Player player) {
        players.add(player);
    }

    public Player findPlayer(String name) {
        for (Player player : players) {
            if (player.getName().equals(name)) {
                return player;
            }
        }
        return null;
    }

    public Player getCurrentPlayer() {
        return players.get(currentIndex);
    }

    public int tokensToWin() {
        int count = players.size();
        if (started) {
            count = startCount;
        }
        if (count == 2) {
            return 7;
        }
        if (count == 3) {
            return 5;
        }
        return 4;
    }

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

    public boolean leave(String name) {
        Player player = findPlayer(name);
        if (player == null) {
            return false;
        }
        if (!started) {
            players.remove(player);
            sendToPlayers("[Spiel] " + name + " hat das Spiel verlassen.");
            return false;
        }
        if (players.size() <= 2) {
            sendToPlayers("[Spiel] " + name + " hat das Spiel verlassen. Das Spiel ist beendet.");
            return true;
        }
        sendToPlayers("[Spiel] " + name + " hat das Spiel verlassen und scheidet aus.");
        boolean wasCurrent = player == getCurrentPlayer();
        int index = players.indexOf(player);
        if (player == markedPlayer) {
            markHit = true;
        }
        if (player == markOwner) {
            markOwner = null;
            markedPlayer = null;
            markHit = false;
        }
        if (player == revived) {
            revived = null;
        }
        players.remove(player);
        if (index < currentIndex) {
            currentIndex = currentIndex - 1;
        }
        if (wasCurrent) {
            currentIndex = (index - 1 + players.size()) % players.size();
            endTurn();
        } else if (markHit) {
            endRoundByBlackMark();
        } else if (countActivePlayers() <= 1) {
            endRound();
        }
        return finished;
    }

    public void sendToPlayers(String nachricht) {
        for (Player player : players) {
            Server.sendToName(player.getName(), nachricht);
        }
    }

    private void sendHand(Player player) {
        Server.sendToName(player.getName(), "[Hand] Deine Karten: " + player.handToText());
    }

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

    private String daysText() {
        String text = "";
        for (int i = 0; i < players.size(); i++) {
            if (i > 0) {
                text = text + ", ";
            }
            text = text + players.get(i).getName() + " " + players.get(i).getDaysSinceDate();
        }
        return text;
    }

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

    public void startGame() {
        started = true;
        startCount = players.size();
        currentIndex = new Random().nextInt(players.size());
        sendToPlayers("[Spiel] Tage seit dem letzten Date: " + daysText());
        startRound();
    }

    private void startRound() {
        occultists.clear();
        occultistOwners.clear();
        revived = null;
        markOwner = null;
        markedPlayer = null;
        markHit = false;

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
            sendHand(player);
        }

        sendToPlayers("[Spiel] Die Runde beginnt. Es spielen: " + namesText());
        startTurn();
    }

    private void drawFor(Player player) {
        Card card = deck.draw();
        if (card == null) {
            card = removedCard;
            removedCard = null;
        }
        if (card != null) {
            player.addCard(card);
        }
    }

    private void startTurn() {
        Player player = getCurrentPlayer();
        player.setProtected(false);
        if (markOwner == player) {
            markOwner = null;
            markedPlayer = null;
        }
        applyCurse(player);
        if (player.isEliminated() || revived != null) {
            endTurn();
            return;
        }
        drawFor(player);
        if (player.getHand().size() < 2) {
            drawFor(player);
        }
        if (player.getHand().isEmpty()) {
            endRound();
            return;
        }
        sendToPlayers("[Spiel] " + player.getName() + " ist am Zug.");
        sendHand(player);
    }

    private void applyCurse(Player player) {
        String curse = player.getCurse();
        if (curse == null) {
            return;
        }
        player.setCurse(null);
        sendToPlayers("[Spiel] Der Fluch des Phantoms wird aufgedeckt: Die Vorhersage für "
                + player.getName() + " war " + curse + ".");
        Card card = firstCard(player);
        if (card != null && card.matches(curse)) {
            sendToPlayers("[Spiel] Die Vorhersage stimmt!");
            eliminate(player);
        } else {
            sendToPlayers("[Spiel] Die Vorhersage stimmt nicht, nichts passiert.");
        }
    }

    private Card firstCard(Player player) {
        if (player.getHand().isEmpty()) {
            return null;
        }
        return player.getHand().get(0);
    }

    public String play(String name, String cardName, String targetName, String extra) {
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
        String error = checkPlay(player, card, targetName, extra);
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
        applyEffect(player, card, target, extra);
        endTurn();
        return null;
    }

    private String checkPlay(Player player, Card card, String targetName, String extra) {
        boolean hatCountess = player.findCard("Countess") != null;
        boolean hatKingOderPrince = player.findCard("King") != null || player.findCard("Prince") != null;
        if (hatCountess && hatKingOderPrince && !card.getName().equals("Countess")) {
            return "Du musst die Countess spielen, weil du King oder Prince hast.";
        }

        if (card.getName().equals("Phantom") && !hasValidTarget(player) && hasOtherPlayableCard(player, card)) {
            return "Das Phantom kann nicht gespielt werden: alle anderen sind geschützt. Spiele die andere Karte.";
        }
        if (!mustChooseTarget(player, card)) {
            return null;
        }
        if (targetName.equals("")) {
            return "Diese Karte braucht ein Ziel: /play " + card.getName().toLowerCase().replace(" ", "")
                    + " Name";
        }
        Player target = findPlayer(targetName);
        if (target == null) {
            return "Es gibt keinen Spieler " + targetName + " im Spiel.";
        }
        if (target.isEliminated()) {
            return target.getName() + " ist schon ausgeschieden.";
        }
        if (target == player && !canTargetSelf(card)) {
            return "Du kannst dich nicht selbst als Ziel wählen.";
        }
        if (target != player && target.isProtected()) {
            return target.getName() + " ist durch die Handmaid geschützt.";
        }
        String name = card.getName();
        if (name.equals("Guard")) {
            return checkGuess(extra, false);
        }
        if (name.equals("Phantom")) {
            return checkGuess(extra, true);
        }
        if (name.equals("Doppelganger")) {
            return checkCopy(player, target, extra);
        }
        return null;
    }

    private boolean hasOtherPlayableCard(Player player, Card card) {
        for (Card other : player.getHand()) {
            if (other != card && !other.getName().equals("Phantom")) {
                return true;
            }
        }
        return false;
    }

    private String checkGuess(String guessName, boolean allowGuard) {
        if (guessName.equals("")) {
            return "Du musst eine Karte raten, z. B. /play guard Bob priest";
        }
        if (!Deck.isCardName(guessName)) {
            return "Die Karte " + guessName + " gibt es nicht.";
        }
        if (!allowGuard && guessName.equalsIgnoreCase("guard")) {
            return "Du darfst nicht Guard raten.";
        }
        return null;
    }

    private String checkCopy(Player player, Player target, String extra) {
        Card theirs = firstCard(target);
        if (!doppelgangerWins(player, target) || theirs == null || !wantsCopy(extra)) {
            return null;
        }
        if (theirs.getName().equals("Guard")) {
            return checkGuess(copyGuess(extra), false);
        }
        if (theirs.getName().equals("Phantom")) {
            return checkGuess(copyGuess(extra), true);
        }
        return null;
    }

    private boolean wantsCopy(String extra) {
        return extra.toLowerCase().startsWith("kopieren");
    }

    private String copyGuess(String extra) {
        String[] teile = extra.trim().split("\\s+");
        if (teile.length > 1) {
            return teile[1];
        }
        return "";
    }

    private boolean needsTarget(Card card) {
        String name = card.getName();
        return name.equals("Guard") || name.equals("Priest") || name.equals("Baron")
                || name.equals("Prince") || name.equals("King") || name.equals("Phantom")
                || name.equals("Black Mark") || name.equals("Doppelganger");
    }

    private boolean canTargetSelf(Card card) {
        return card.getName().equals("Prince") || card.getName().equals("Black Mark");
    }

    private boolean hasValidTarget(Player player) {
        for (Player other : players) {
            if (other != player && !other.isEliminated() && !other.isProtected()) {
                return true;
            }
        }
        return false;
    }

    private boolean mustChooseTarget(Player player, Card card) {
        if (!needsTarget(card)) {
            return false;
        }
        return canTargetSelf(card) || hasValidTarget(player);
    }

    private void applyEffect(Player player, Card card, Player target, String extra) {
        if (needsTarget(card) && target == null) {
            sendToPlayers("[Spiel] Niemand kann gewählt werden, die Karte hat keine Wirkung.");
        } else if (card.getName().equals("Doppelganger")) {
            doppelganger(player, target, extra);
        } else if (target != null && target != player && canBeReflected(card) && useMirror(target)) {
            sendToPlayers("[Spiel] " + target.getName() + " wirft den Effekt auf "
                    + player.getName() + " zurück!");
            runEffect(card, player, player, extra);
        } else {
            runEffect(card, player, target, extra);
        }
    }

    private boolean canBeReflected(Card card) {
        String name = card.getName();
        return name.equals("Guard") || name.equals("Priest") || name.equals("Baron")
                || name.equals("Prince") || name.equals("King") || name.equals("Phantom");
    }

    private boolean useMirror(Player target) {
        if (target.isMirrorActive()) {
            target.setMirrorActive(false);
            return true;
        }
        Card mirror = target.findCard("Mirror");
        if (mirror != null) {
            target.playCard(mirror);
            sendToPlayers("[Spiel] " + target.getName() + " legt den Mirror als Schutz ab.");
            return true;
        }
        return false;
    }

    private void runEffect(Card card, Player player, Player target, String extra) {
        String name = card.getName();
        if (name.equals("Guard")) {
            guard(player, target, extra);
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
            sendToPlayers("[Spiel] " + player.getName() + " hat die Princess abgelegt.");
            eliminate(player);
        } else if (name.equals("Countess")) {
            sendToPlayers("[Spiel] Die Countess hat keine Wirkung.");
        } else if (name.equals("Phantom")) {
            phantom(player, target, extra);
        } else if (name.equals("Occultist")) {
            occultist(player, card);
        } else if (name.equals("Mirror")) {
            mirror(player);
        } else if (name.equals("Black Mark")) {
            blackMark(player, target);
        } else if (name.equals("Doppelganger")) {
            doppelganger(player, target, "");
        } else {
            sendToPlayers("[Spiel] " + name + " hat keine Wirkung.");
        }
    }

    private void guard(Player player, Player target, String guessName) {
        Card theirs = firstCard(target);
        if (theirs != null && theirs.matches(guessName)) {
            sendToPlayers("[Spiel] " + player.getName() + " rät " + guessName + " bei "
                    + target.getName() + ": Treffer!");
            eliminate(target);
        } else {
            sendToPlayers("[Spiel] " + player.getName() + " rät " + guessName + " bei "
                    + target.getName() + ": falsch.");
        }
    }

    private void priest(Player player, Player target) {
        Server.sendToName(player.getName(), "[Info] " + target.getName() + " hat: " + target.handToText());
    }

    private void baron(Player player, Player target) {
        Server.sendToName(player.getName(), "[Info] " + target.getName() + " hat: " + target.handToText());
        Server.sendToName(target.getName(), "[Info] " + player.getName() + " hat: " + player.handToText());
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

    private void handmaid(Player player) {
        player.setProtected(true);
        sendToPlayers("[Spiel] " + player.getName() + " ist bis zum nächsten eigenen Zug geschützt.");
    }

    private void prince(Player target) {
        Card dropped = firstCard(target);
        if (dropped != null) {
            target.playCard(dropped);
            sendToPlayers("[Spiel] " + target.getName() + " legt " + dropped + " ab.");
            if (dropped.getName().equals("Princess")) {
                eliminate(target);
                return;
            }
        }
        drawFor(target);
        sendHand(target);
    }

    private void king(Player player, Player target) {
        if (player == target || player.getHand().isEmpty() || target.getHand().isEmpty()) {
            sendToPlayers("[Spiel] King: Es findet kein Tausch statt.");
            return;
        }
        ArrayList<Card> mine = new ArrayList<>(player.getHand());
        ArrayList<Card> theirs = new ArrayList<>(target.getHand());
        player.getHand().clear();
        target.getHand().clear();
        for (Card card : theirs) {
            player.addCard(card);
        }
        for (Card card : mine) {
            target.addCard(card);
        }
        sendToPlayers("[Spiel] " + player.getName() + " und " + target.getName() + " tauschen ihre Karten.");
        sendHand(player);
        sendHand(target);
    }

    private void phantom(Player player, Player target, String guess) {
        target.setCurse(guess);
        sendToPlayers("[Spiel] Das Phantom verflucht " + target.getName() + ". Die Vorhersage ist geheim.");
        Server.sendToName(player.getName(), "[Info] Deine Vorhersage für " + target.getName() + ": " + guess);
    }

    private void occultist(Player player, Card card) {
        player.getDiscardPile().remove(card);
        occultists.add(new Card(card.getName(), card.getValue()));
        occultistOwners.add(player);
        sendToPlayers("[Spiel] Der Occultist liegt offen auf dem Tisch. Der nächste Spieler, der ausscheiden würde, wird wiederbelebt.");
    }

    private void mirror(Player player) {
        player.setMirrorActive(true);
        sendToPlayers("[Spiel] " + player.getName() + " stellt einen Mirror auf. Der nächste Karteneffekt gegen ihn wird zurückgeworfen.");
    }

    private void blackMark(Player player, Player target) {
        markOwner = player;
        markedPlayer = target;
        sendToPlayers("[Spiel] " + player.getName() + " markiert " + target.getName() + " mit dem Black Mark.");
    }

    private void doppelganger(Player player, Player target, String extra) {
        int mine = player.getDaysSinceDate();
        int theirs = target.getDaysSinceDate();
        if (!doppelgangerWins(player, target)) {
            sendToPlayers("[Spiel] Doppelganger: " + player.getName() + " (" + mine + " Tage) verliert gegen "
                    + target.getName() + " (" + theirs + " Tage).");
            eliminate(player);
            return;
        }
        sendToPlayers("[Spiel] Doppelganger: " + player.getName() + " (" + mine + " Tage) gewinnt gegen "
                + target.getName() + " (" + theirs + " Tage).");
        Card card = firstCard(target);
        if (card == null) {
            return;
        }
        Server.sendToName(player.getName(), "[Info] " + target.getName() + " hat: " + target.handToText());
        if (wantsCopy(extra)) {
            sendToPlayers("[Spiel] " + player.getName() + " kopiert " + card + ".");
            runEffect(card, player, target, copyGuess(extra));
        }
    }

    private boolean doppelgangerWins(Player player, Player target) {
        return player.getDaysSinceDate() > target.getDaysSinceDate();
    }

    private void eliminate(Player player) {
        int index = findOccultistFor(player);
        if (index >= 0 && !player.isProtected()) {
            revive(player, index);
            return;
        }
        player.eliminate();
        sendToPlayers("[Spiel] " + player.getName() + " scheidet aus. Abgelegt: " + player.getDiscardPile());
        if (player == markedPlayer) {
            markHit = true;
        }
    }

    private int findOccultistFor(Player player) {
        for (int i = 0; i < occultists.size(); i++) {
            if (occultistOwners.get(i) != player) {
                return i;
            }
        }
        return -1;
    }

    private void revive(Player player, int index) {
        occultistOwners.get(index).getDiscardPile().add(occultists.get(index));
        occultists.remove(index);
        occultistOwners.remove(index);

        sendToPlayers("[Spiel] Der Occultist belebt " + player.getName() + " wieder.");
        player.discardHand();
        drawFor(player);
        drawFor(player);
        int sum = 0;
        for (Card card : player.getHand()) {
            sum = sum + card.getValue();
        }
        sendHand(player);
        sendToPlayers("[Spiel] " + player.getName() + " hat jetzt zusammen den Wert " + sum + ".");
        int start = players.indexOf(player);
        for (int k = 1; k < players.size(); k++) {
            Player other = players.get((start + k) % players.size());
            if (!other.isProtected() && !other.isEliminated() && other.getHandValue() > sum) {
                sendToPlayers("[Spiel] " + other.getName() + " hat mehr als " + sum + ".");
                eliminate(other);
            }
        }
        if (!player.isEliminated()) {
            revived = player;
        }
    }

    private void endTurn() {
        if (revived != null && revived.isEliminated()) {
            revived = null;
        }
        if (markHit) {
            endRoundByBlackMark();
        } else if (countActivePlayers() <= 1) {
            revived = null;
            endRound();
        } else if (revived != null) {
            giveTurnToRevived();
        } else if (deck.isEmpty()) {
            endRound();
        } else {
            nextPlayer();
            startTurn();
        }
    }

    private void giveTurnToRevived() {
        Player player = revived;
        revived = null;
        if (player.getHand().isEmpty()) {
            endRound();
            return;
        }
        currentIndex = players.indexOf(player);
        player.setProtected(false);
        sendToPlayers("[Spiel] " + player.getName() + " ist sofort am Zug.");
        sendHand(player);
    }

    private int countActivePlayers() {
        int count = 0;
        for (Player player : players) {
            if (!player.isEliminated()) {
                count = count + 1;
            }
        }
        return count;
    }

    private void nextPlayer() {
        currentIndex = (currentIndex + 1) % players.size();
        while (players.get(currentIndex).isEliminated()) {
            currentIndex = (currentIndex + 1) % players.size();
        }
    }

    private void endRound() {
        sendToPlayers("[Spiel] Rundenende. Handkarten: " + handsText());
        finishRound(findWinners());
    }

    private void endRoundByBlackMark() {
        markHit = false;
        sendToPlayers("[Spiel] Black Mark: " + markedPlayer.getName() + " ist ausgeschieden. Die Runde endet sofort.");
        ArrayList<Player> winners = new ArrayList<>();
        winners.add(markOwner);
        finishRound(winners);
    }

    private void finishRound(ArrayList<Player> winners) {
        boolean gameWon = false;
        for (Player winner : winners) {
            winner.addToken();
            sendToPlayers("[Spiel] " + winner.getName() + " gewinnt die Runde und bekommt einen Token.");
            if (winner.getTokens() >= tokensToWin()) {
                gameWon = true;
                sendToPlayers("[Spiel] " + winner.getName() + " gewinnt das Spiel!");
            }
        }
        sendToPlayers(scoreText());
        if (gameWon) {
            finished = true;
        } else {
            if (!winners.isEmpty() && players.contains(winners.get(0))) {
                currentIndex = players.indexOf(winners.get(0));
            }
            startRound();
        }
    }

    private ArrayList<Player> findWinners() {
        int bestValue = -1;
        for (Player player : players) {
            if (!player.isEliminated() && player.getHandValue() > bestValue) {
                bestValue = player.getHandValue();
            }
        }
        int bestSum = -1;
        for (Player player : players) {
            if (!player.isEliminated() && player.getHandValue() == bestValue
                    && player.getDiscardSum() > bestSum) {
                bestSum = player.getDiscardSum();
            }
        }
        ArrayList<Player> winners = new ArrayList<>();
        for (Player player : players) {
            if (!player.isEliminated() && player.getHandValue() == bestValue
                    && player.getDiscardSum() == bestSum) {
                winners.add(player);
            }
        }
        return winners;
    }
}
