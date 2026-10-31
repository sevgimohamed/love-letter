package chat;

import java.util.ArrayList;
import java.util.Random;

/**
 * Ein Spiel Love Letter.
 * <ul>
 *   <li>kennt alle Spieler, das Deck und ob das Spiel schon läuft</li>
 *   <li>bereitet Runden vor (mischen, Karten austeilen)</li>
 *   <li>führt Spielzüge aus und wendet die Karteneffekte an (8 Originalkarten + 5 neue)</li>
 *   <li>beendet Runden, vergibt Tokens und erkennt den Spielsieger</li>
 *   <li>schickt Spielereignisse an die Spieler</li>
 * </ul>
 */
public class Game {

    /** Kleinste erlaubte Spielerzahl. */
    public static final int MIN_PLAYERS = 2;

    /** Größte erlaubte Spielerzahl. */
    public static final int MAX_PLAYERS = 4;

    /** Alle Spieler in der Reihenfolge, in der sie beigetreten sind. */
    private ArrayList<Player> players = new ArrayList<>();

    /** Offen aus dem Spiel genommene Karten (nur bei 2 Spielern). */
    private ArrayList<Card> openCards = new ArrayList<>();

    /** Der Nachziehstapel der aktuellen Runde. */
    private Deck deck;

    /** Die Karte, die verdeckt aus dem Spiel genommen wurde (wird gebraucht, wenn das Deck leer ist). */
    private Card removedCard;

    /** {@code true}, sobald das Spiel gestartet wurde. */
    private boolean started = false;

    /** {@code true}, wenn jemand das ganze Spiel gewonnen hat. */
    private boolean finished = false;

    /** Position des Spielers in der Liste, der gerade am Zug ist. */
    private int currentIndex = 0;

    /** Alle ausgespielten Occultists (liegen offen auf dem Tisch), der älteste zuerst. */
    private ArrayList<Card> occultists = new ArrayList<>();

    /** Zu jedem Occultist der Spieler, der ihn ausgespielt hat (gleiche Reihenfolge). */
    private ArrayList<Player> occultistOwners = new ArrayList<>();

    /** Anzahl der Spieler beim Start (davon hängt ab, wie viele Tokens man zum Sieg braucht). */
    private int startCount = 0;

    /** Der Spieler, der gerade wiederbelebt wurde und sofort dran ist, oder {@code null}. */
    private Player revived = null;

    /** Der Spieler, der das Black Mark ausgespielt hat. */
    private Player markOwner = null;

    /** Der Spieler, auf dem das Black Mark liegt. */
    private Player markedPlayer = null;

    /** {@code true}, wenn der markierte Spieler ausgeschieden ist (die Runde endet dann sofort). */
    private boolean markHit = false;

    // ---------------------------------------------------------------
    // Spieler verwalten
    // ---------------------------------------------------------------

    /**
     * Gibt alle Spieler zurück.
     *
     * @return Liste der Spieler
     */
    public ArrayList<Player> getPlayers() {
        return players;
    }

    /**
     * Prüft, ob das Spiel schon gestartet wurde.
     *
     * @return {@code true}, wenn das Spiel läuft
     */
    public boolean isStarted() {
        return started;
    }

    /**
     * Prüft, ob das Spiel zu Ende ist.
     *
     * @return {@code true}, wenn jemand das Spiel gewonnen hat
     */
    public boolean isFinished() {
        return finished;
    }

    /**
     * Prüft, ob schon die höchste Spielerzahl erreicht ist.
     *
     * @return {@code true}, wenn kein Spieler mehr beitreten kann
     */
    public boolean isFull() {
        return players.size() >= MAX_PLAYERS;
    }

    /**
     * Fügt einen Spieler hinzu.
     *
     * @param player der neue Spieler
     */
    public void addPlayer(Player player) {
        players.add(player);
    }

    /**
     * Sucht einen Spieler anhand seines Namens.
     *
     * @param name Name des Spielers
     * @return der Spieler, oder {@code null}, wenn er nicht im Spiel ist
     */
    public Player findPlayer(String name) {
        for (Player player : players) {
            if (player.getName().equals(name)) {
                return player;
            }
        }
        return null;
    }

    /**
     * Gibt den Spieler zurück, der gerade am Zug ist.
     *
     * @return der aktuelle Spieler
     */
    public Player getCurrentPlayer() {
        return players.get(currentIndex);
    }

    /**
     * Gibt zurück, wie viele Tokens man zum Gewinnen braucht.
     * <ul>
     *   <li>2 Spieler: 7 Tokens</li>
     *   <li>3 Spieler: 5 Tokens</li>
     *   <li>4 Spieler: 4 Tokens</li>
     *   <li>gilt für die Spielerzahl beim Start (auch wenn später jemand geht)</li>
     * </ul>
     *
     * @return Anzahl der Tokens zum Sieg
     */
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

    /**
     * Gibt den Punktestand als Text zurück.
     *
     * @return Text mit den Tokens aller Spieler
     */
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

    /**
     * Ein Spieler verlässt das Spiel (z. B. Verbindung weg oder "bye").
     * <ul>
     *   <li>Spiel noch nicht gestartet: der Spieler wird einfach entfernt</li>
     *   <li>nur 2 Spieler: das ganze Spiel wird beendet</li>
     *   <li>3 oder 4 Spieler: der Spieler scheidet aus und das Spiel geht ohne ihn weiter</li>
     *   <li>war er am Zug, ist der nächste Spieler dran</li>
     * </ul>
     *
     * @param name Name des Spielers
     * @return {@code true}, wenn das Spiel dadurch zu Ende ist
     */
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

    // ---------------------------------------------------------------
    // Nachrichten
    // ---------------------------------------------------------------

    /**
     * Schickt eine Nachricht an alle Spieler dieses Spiels.
     *
     * @param nachricht Text der Nachricht
     */
    public void sendToPlayers(String nachricht) {
        for (Player player : players) {
            Server.sendToName(player.getName(), nachricht);
        }
    }

    /**
     * Schickt einem Spieler seine Handkarten (geheim, nur an ihn).
     *
     * @param player der Spieler
     */
    private void sendHand(Player player) {
        Server.sendToName(player.getName(), "[Hand] Deine Karten: " + player.handToText());
    }

    /**
     * Gibt die Namen aller Spieler als Text zurück, z. B. "Anna, Bob".
     *
     * @return Namen, durch Kommas getrennt
     */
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

    /**
     * Gibt die Tage seit dem letzten Date aller Spieler als Text zurück.
     *
     * @return Text wie "Anna 12, Bob 5"
     */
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

    /**
     * Gibt die Handkarten aller Spieler, die noch dabei sind, als Text zurück.
     *
     * @return Text wie "Anna: Priest (2), Bob: Guard (1)"
     */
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

    // ---------------------------------------------------------------
    // Spiel und Runde starten
    // ---------------------------------------------------------------

    /**
     * Startet das Spiel mit der ersten Runde.
     * <ul>
     *   <li>der Startspieler wird zufällig bestimmt</li>
     *   <li>alle erfahren die Tage seit dem letzten Date (für den Doppelganger)</li>
     * </ul>
     */
    public void startGame() {
        started = true;
        startCount = players.size();
        currentIndex = new Random().nextInt(players.size());
        sendToPlayers("[Spiel] Tage seit dem letzten Date: " + daysText());
        startRound();
    }

    /**
     * Startet eine Runde.
     * <ul>
     *   <li>alles aus der letzten Runde vergessen (Occultist, Black Mark ...)</li>
     *   <li>neues Deck erzeugen und mischen</li>
     *   <li>eine Karte verdeckt entfernen, bei 2 Spielern noch 3 offen</li>
     *   <li>jedem Spieler eine Karte geben (jeder sieht nur seine eigene)</li>
     *   <li>der Spieler an der Position {@code currentIndex} beginnt</li>
     * </ul>
     */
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

    /**
     * Zieht eine Karte für einen Spieler.
     * <ul>
     *   <li>ist das Deck leer, kommt die verdeckt entfernte Karte dran</li>
     * </ul>
     *
     * @param player der Spieler, der zieht
     */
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

    /**
     * Beginnt den Zug des aktuellen Spielers.
     * <ul>
     *   <li>sein Schutz (Handmaid) endet, ein Black Mark von ihm läuft aus</li>
     *   <li>ein Phantom-Fluch wird vor dem Ziehen aufgedeckt</li>
     *   <li>er zieht eine Karte (mit leerer Hand: zwei Karten)</li>
     *   <li>hat er gar keine Karte mehr (Deck leer), endet die Runde</li>
     *   <li>alle erfahren, wer dran ist; er bekommt seine Handkarten geheim</li>
     * </ul>
     */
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

    /**
     * Deckt den Phantom-Fluch auf (falls einer auf dem Spieler liegt).
     * <ul>
     *   <li>passt die Handkarte zur Vorhersage, scheidet der Spieler aus</li>
     *   <li>sonst passiert nichts</li>
     * </ul>
     *
     * @param player der Spieler, dessen Zug beginnt
     */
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

    /**
     * Gibt die erste Handkarte eines Spielers zurück.
     *
     * @param player der Spieler
     * @return die Karte, oder {@code null}, wenn die Hand leer ist
     */
    private Card firstCard(Player player) {
        if (player.getHand().isEmpty()) {
            return null;
        }
        return player.getHand().get(0);
    }

    // ---------------------------------------------------------------
    // Eine Karte spielen
    // ---------------------------------------------------------------

    /**
     * Spielt eine Karte aus.
     * <ul>
     *   <li>prüft zuerst alles, was falsch sein kann (dann passiert nichts)</li>
     *   <li>legt die Karte ab und führt ihren Effekt aus</li>
     *   <li>beendet danach den Zug</li>
     * </ul>
     *
     * @param name       Name des Spielers, der die Karte spielt
     * @param cardName   Name der Karte, z. B. "guard"
     * @param targetName Name des Ziels (leer, wenn die Karte keins braucht)
     * @param extra      Zusatz: geratene Karte (Guard, Phantom) oder "kopieren [Karte]" (Doppelganger)
     * @return eine Fehlermeldung, oder {@code null}, wenn alles geklappt hat
     */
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

    /**
     * Prüft, ob die Karte gespielt werden darf (Regeln, Ziel, Zusatz).
     *
     * @param player     der Spieler am Zug
     * @param card       die Karte, die er spielen will
     * @param targetName Name des Ziels
     * @param extra      geratene Karte oder "kopieren [Karte]"
     * @return eine Fehlermeldung, oder {@code null}, wenn alles in Ordnung ist
     */
    private String checkPlay(Player player, Card card, String targetName, String extra) {
        // Countess-Regel: mit King oder Prince muss die Countess gespielt werden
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

    /**
     * Prüft, ob der Spieler noch eine andere Karte hat, die kein Phantom ist.
     * <ul>
     *   <li>wenn nicht (nur Phantome auf der Hand), darf das Phantom ausnahmsweise
     *       ohne Wirkung gespielt werden, sonst käme der Spieler nicht weiter</li>
     * </ul>
     *
     * @param player der Spieler am Zug
     * @param card   das Phantom, das er spielen will
     * @return {@code true}, wenn er stattdessen eine andere Karte spielen kann
     */
    private boolean hasOtherPlayableCard(Player player, Card card) {
        for (Card other : player.getHand()) {
            if (other != card && !other.getName().equals("Phantom")) {
                return true;
            }
        }
        return false;
    }

    /**
     * Prüft die Karte, die man raten (Guard) oder aufschreiben (Phantom) soll.
     *
     * @param guessName  die genannte Karte
     * @param allowGuard {@code true}, wenn auch "Guard" erlaubt ist (beim Phantom)
     * @return eine Fehlermeldung, oder {@code null}, wenn alles in Ordnung ist
     */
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

    /**
     * Prüft beim Doppelganger, ob für das Kopieren alles angegeben ist.
     * <ul>
     *   <li>nur wichtig, wenn man den Vergleich gewinnt und kopieren will</li>
     *   <li>wird ein Guard oder Phantom kopiert, muss auch eine Karte genannt werden</li>
     * </ul>
     *
     * @param player der Spieler am Zug
     * @param target das Ziel
     * @param extra  "kopieren [Karte]" oder leer
     * @return eine Fehlermeldung, oder {@code null}, wenn alles in Ordnung ist
     */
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

    /**
     * Prüft, ob der Spieler beim Doppelganger kopieren will.
     *
     * @param extra der Zusatz, z. B. "kopieren priest"
     * @return {@code true}, wenn der Zusatz mit "kopieren" beginnt
     */
    private boolean wantsCopy(String extra) {
        return extra.toLowerCase().startsWith("kopieren");
    }

    /**
     * Gibt die Karte zurück, die beim Kopieren eines Guard oder Phantom genannt wurde.
     *
     * @param extra der Zusatz, z. B. "kopieren priest"
     * @return der zweite Teil des Zusatzes (leer, wenn es keinen gibt)
     */
    private String copyGuess(String extra) {
        String[] teile = extra.trim().split("\\s+");
        if (teile.length > 1) {
            return teile[1];
        }
        return "";
    }

    /**
     * Prüft, ob die Karte ein Ziel braucht.
     *
     * @param card die Karte
     * @return {@code true} bei Guard, Priest, Baron, Prince, King, Phantom, Black Mark und Doppelganger
     */
    private boolean needsTarget(Card card) {
        String name = card.getName();
        return name.equals("Guard") || name.equals("Priest") || name.equals("Baron")
                || name.equals("Prince") || name.equals("King") || name.equals("Phantom")
                || name.equals("Black Mark") || name.equals("Doppelganger");
    }

    /**
     * Prüft, ob man sich mit der Karte selbst als Ziel wählen darf.
     *
     * @param card die Karte
     * @return {@code true} beim Prince und beim Black Mark
     */
    private boolean canTargetSelf(Card card) {
        return card.getName().equals("Prince") || card.getName().equals("Black Mark");
    }

    /**
     * Prüft, ob es einen anderen Spieler gibt, den man wählen darf
     * (nicht ausgeschieden und nicht geschützt).
     *
     * @param player der Spieler am Zug
     * @return {@code true}, wenn es ein gültiges Ziel gibt
     */
    private boolean hasValidTarget(Player player) {
        for (Player other : players) {
            if (other != player && !other.isEliminated() && !other.isProtected()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Prüft, ob der Spieler für diese Karte ein Ziel angeben muss.
     * <ul>
     *   <li>Prince und Black Mark haben immer ein Ziel (man darf sich selbst wählen)</li>
     *   <li>sind alle anderen geschützt, wird die Karte ohne Ziel und ohne Wirkung gespielt</li>
     * </ul>
     *
     * @param player der Spieler am Zug
     * @param card   die Karte
     * @return {@code true}, wenn ein Ziel nötig ist
     */
    private boolean mustChooseTarget(Player player, Card card) {
        if (!needsTarget(card)) {
            return false;
        }
        return canTargetSelf(card) || hasValidTarget(player);
    }

    // ---------------------------------------------------------------
    // Karteneffekte
    // ---------------------------------------------------------------

    /**
     * Führt den Effekt einer gespielten Karte aus.
     * <ul>
     *   <li>der Doppelganger hat einen eigenen Ablauf und kann nicht zurückgeworfen werden</li>
     *   <li>hat das Ziel einen Mirror, trifft der Effekt den Spieler selbst (er ist sein eigenes Ziel)</li>
     *   <li>sonst läuft der Effekt normal</li>
     * </ul>
     *
     * @param player der Spieler, der die Karte gespielt hat
     * @param card   die gespielte Karte
     * @param target das Ziel (kann {@code null} sein)
     * @param extra  geratene Karte oder "kopieren [Karte]"
     */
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

    /**
     * Prüft, ob ein Mirror den Effekt dieser Karte zurückwerfen kann.
     *
     * @param card die gespielte Karte
     * @return {@code true} bei Guard, Priest, Baron, Prince, King und Phantom
     */
    private boolean canBeReflected(Card card) {
        String name = card.getName();
        return name.equals("Guard") || name.equals("Priest") || name.equals("Baron")
                || name.equals("Prince") || name.equals("King") || name.equals("Phantom");
    }

    /**
     * Benutzt den Mirror eines Spielers, falls er einen hat.
     * <ul>
     *   <li>erst der aktive Mirror (vorher auf dem eigenen Zug gespielt)</li>
     *   <li>dann ein Mirror auf der Hand: er wird sofort abgelegt (Schutzmaßnahme)</li>
     * </ul>
     *
     * @param target der Spieler, auf den der Effekt zielt
     * @return {@code true}, wenn der Effekt zurückgeworfen wird
     */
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

    /**
     * Führt den Effekt einer Karte aus (ohne Mirror-Prüfung).
     *
     * @param card   die Karte, deren Effekt ausgeführt wird
     *               (der Doppelganger kommt hier nur vor, wenn er kopiert wird: eine Kette endet nach einer Runde)
     * @param player der Spieler, der den Effekt auslöst
     * @param target das Ziel (kann {@code null} sein)
     * @param extra  geratene Karte
     */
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

    /**
     * Guard: Rät die Handkarte des Ziels. Bei einem Treffer scheidet das Ziel aus.
     *
     * @param player    wer den Guard gespielt hat
     * @param target    das Ziel
     * @param guessName die geratene Karte
     */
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

    /**
     * Priest: Der Spieler sieht die Handkarte des Ziels (nur er).
     *
     * @param player wer den Priest gespielt hat
     * @param target das Ziel
     */
    private void priest(Player player, Player target) {
        Server.sendToName(player.getName(), "[Info] " + target.getName() + " hat: " + target.handToText());
    }

    /**
     * Baron: Beide vergleichen ihre Handkarten, wer weniger hat, scheidet aus.
     *
     * @param player wer den Baron gespielt hat
     * @param target das Ziel
     */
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

    /**
     * Handmaid: Der Spieler ist bis zu seinem nächsten Zug geschützt.
     *
     * @param player wer die Handmaid gespielt hat
     */
    private void handmaid(Player player) {
        player.setProtected(true);
        sendToPlayers("[Spiel] " + player.getName() + " ist bis zum nächsten eigenen Zug geschützt.");
    }

    /**
     * Prince: Das Ziel legt seine Handkarte ab und zieht eine neue.
     * <ul>
     *   <li>war es die Princess, scheidet das Ziel aus</li>
     *   <li>ist das Deck leer, wird die verdeckt entfernte Karte gezogen</li>
     * </ul>
     *
     * @param target das Ziel (kann auch der Spieler selbst sein)
     */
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

    /**
     * King: Der Spieler tauscht seine Handkarte mit dem Ziel.
     * <ul>
     *   <li>kein Tausch, wenn einer keine Karte hat oder das Ziel der Spieler selbst ist (Mirror)</li>
     * </ul>
     *
     * @param player wer den King gespielt hat
     * @param target das Ziel
     */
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

    /**
     * Phantom: Auf das Ziel kommt ein Fluch mit einer geheimen Vorhersage.
     * <ul>
     *   <li>zu Beginn des nächsten Zugs des Ziels wird sie aufgedeckt</li>
     *   <li>der Fluch bleibt auch, wenn der Phantom-Spieler ausscheidet</li>
     * </ul>
     *
     * @param player wer das Phantom gespielt hat
     * @param target das Ziel
     * @param guess  der aufgeschriebene Kartenname
     */
    private void phantom(Player player, Player target, String guess) {
        target.setCurse(guess);
        sendToPlayers("[Spiel] Das Phantom verflucht " + target.getName() + ". Die Vorhersage ist geheim.");
        Server.sendToName(player.getName(), "[Info] Deine Vorhersage für " + target.getName() + ": " + guess);
    }

    /**
     * Occultist: Die Karte liegt offen auf dem Tisch.
     * <ul>
     *   <li>liegen mehrere Occultists, belebt jeder einen Spieler (nacheinander, der älteste zuerst)</li>
     *   <li>der nächste Spieler, der ausscheiden würde, wird wiederbelebt</li>
     *   <li>erst nach der Wiederbelebung kommt der Occultist auf den Ablagestapel</li>
     * </ul>
     *
     * @param player wer den Occultist gespielt hat
     * @param card   die Karte (oder eine Kopie, wenn sie über den Doppelganger kam)
     */
    private void occultist(Player player, Card card) {
        player.getDiscardPile().remove(card);
        occultists.add(new Card(card.getName(), card.getValue()));
        occultistOwners.add(player);
        sendToPlayers("[Spiel] Der Occultist liegt offen auf dem Tisch. Der nächste Spieler, der ausscheiden würde, wird wiederbelebt.");
    }

    /**
     * Mirror: Der nächste Karteneffekt gegen den Spieler wird zurückgeworfen (einmalig).
     * <ul>
     *   <li>der Mirror bleibt aktiv, bis wirklich ein Effekt gegen den Spieler gespielt wird</li>
     * </ul>
     *
     * @param player wer den Mirror gespielt hat
     */
    private void mirror(Player player) {
        player.setMirrorActive(true);
        sendToPlayers("[Spiel] " + player.getName() + " stellt einen Mirror auf. Der nächste Karteneffekt gegen ihn wird zurückgeworfen.");
    }

    /**
     * Black Mark: Ein Spieler wird offen markiert.
     * <ul>
     *   <li>scheidet er bis zum nächsten Zug des Spielers aus, endet die Runde sofort</li>
     *   <li>der Spieler, der das Black Mark gespielt hat, gewinnt dann die Runde</li>
     * </ul>
     *
     * @param player wer das Black Mark gespielt hat
     * @param target der markierte Spieler (kann der Spieler selbst sein)
     */
    private void blackMark(Player player, Player target) {
        markOwner = player;
        markedPlayer = target;
        sendToPlayers("[Spiel] " + player.getName() + " markiert " + target.getName() + " mit dem Black Mark.");
    }

    /**
     * Doppelganger: Vergleicht die Tage seit dem letzten Date.
     * <ul>
     *   <li>gewinnt der Spieler (mehr Tage), sieht er die Karte des Ziels und darf sie kopieren</li>
     *   <li>bei Niederlage oder Gleichstand scheidet der Spieler aus</li>
     * </ul>
     *
     * @param player wer den Doppelganger gespielt hat
     * @param target das Ziel
     * @param extra  "kopieren [Karte]", wenn er kopieren will
     */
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

    /**
     * Prüft, ob der Spieler den Vergleich beim Doppelganger gewinnt.
     *
     * @param player wer den Doppelganger spielt
     * @param target das Ziel
     * @return {@code true}, wenn der Spieler mehr Tage seit dem letzten Date hat (Gleichstand = verloren)
     */
    private boolean doppelgangerWins(Player player, Player target) {
        return player.getDaysSinceDate() > target.getDaysSinceDate();
    }

    // ---------------------------------------------------------------
    // Ausscheiden, Wiederbeleben
    // ---------------------------------------------------------------

    /**
     * Lässt einen Spieler ausscheiden und sagt es allen.
     * <ul>
     *   <li>liegt ein Occultist auf dem Tisch, wird der Spieler stattdessen wiederbelebt
     *       (außer er hat alle Occultists gespielt oder ist geschützt)</li>
     *   <li>war der Spieler mit dem Black Mark markiert, endet die Runde nach diesem Zug</li>
     * </ul>
     *
     * @param player der Spieler, der ausscheidet
     */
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

    /**
     * Sucht den ältesten Occultist, der diesen Spieler wiederbeleben kann.
     * <ul>
     *   <li>der Spieler darf den Occultist nicht selbst ausgespielt haben</li>
     * </ul>
     *
     * @param player der Spieler, der ausscheiden würde
     * @return die Position in der Liste, oder -1, wenn es keinen Occultist gibt
     */
    private int findOccultistFor(Player player) {
        for (int i = 0; i < occultists.size(); i++) {
            if (occultistOwners.get(i) != player) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Belebt einen Spieler mit einem Occultist wieder.
     * <ul>
     *   <li>der Spieler legt seine Handkarten ab und zieht zwei neue</li>
     *   <li>alle anderen mit einem höheren Kartenwert als die Summe scheiden aus
     *       (ausgenommen: geschützte Spieler; Reihenfolge wie beim Spielen)</li>
     *   <li>scheidet dabei jemand aus und liegt noch ein Occultist, wird auch er wiederbelebt</li>
     *   <li>der wiederbelebte Spieler ist danach sofort am Zug</li>
     *   <li>der benutzte Occultist kommt auf den Ablagestapel seines Spielers</li>
     * </ul>
     *
     * @param player der Spieler, der wiederbelebt wird
     * @param index  Position des benutzten Occultists in der Liste
     */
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

    // ---------------------------------------------------------------
    // Zugende, Rundenende, Spielende
    // ---------------------------------------------------------------

    /**
     * Beendet den Zug.
     * <ul>
     *   <li>Black Mark getroffen: die Runde endet, der Black-Mark-Spieler gewinnt</li>
     *   <li>nur noch ein Spieler übrig: die Runde endet</li>
     *   <li>ein Spieler wurde wiederbelebt: er ist sofort am Zug</li>
     *   <li>Deck leer: die Runde endet</li>
     *   <li>sonst ist der nächste Spieler dran</li>
     * </ul>
     */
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

    /**
     * Gibt dem wiederbelebten Spieler sofort den Zug (er hat schon seine zwei Karten).
     * Hat er keine Karte bekommen (Deck leer), endet die Runde.
     */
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

    /**
     * Zählt die Spieler, die noch nicht ausgeschieden sind.
     *
     * @return Anzahl der Spieler, die noch dabei sind
     */
    private int countActivePlayers() {
        int count = 0;
        for (Player player : players) {
            if (!player.isEliminated()) {
                count = count + 1;
            }
        }
        return count;
    }

    /**
     * Setzt {@code currentIndex} auf den nächsten Spieler, der noch nicht ausgeschieden ist.
     */
    private void nextPlayer() {
        currentIndex = (currentIndex + 1) % players.size();
        while (players.get(currentIndex).isEliminated()) {
            currentIndex = (currentIndex + 1) % players.size();
        }
    }

    /**
     * Beendet die Runde normal.
     * <ul>
     *   <li>die Handkarten werden aufgedeckt</li>
     *   <li>die Gewinner werden bestimmt</li>
     * </ul>
     */
    private void endRound() {
        sendToPlayers("[Spiel] Rundenende. Handkarten: " + handsText());
        finishRound(findWinners());
    }

    /**
     * Beendet die Runde sofort wegen des Black Marks.
     * <ul>
     *   <li>der Spieler, der das Black Mark gespielt hat, gewinnt allein</li>
     * </ul>
     */
    private void endRoundByBlackMark() {
        markHit = false;
        sendToPlayers("[Spiel] Black Mark: " + markedPlayer.getName() + " ist ausgeschieden. Die Runde endet sofort.");
        ArrayList<Player> winners = new ArrayList<>();
        winners.add(markOwner);
        finishRound(winners);
    }

    /**
     * Schließt die Runde ab.
     * <ul>
     *   <li>die Gewinner bekommen einen Token</li>
     *   <li>hat jemand genug Tokens, ist das Spiel zu Ende</li>
     *   <li>sonst beginnt die nächste Runde, der Gewinner fängt an</li>
     * </ul>
     *
     * @param winners die Gewinner der Runde
     */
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

    /**
     * Sucht die Gewinner der Runde.
     * <ul>
     *   <li>wer die höchste Handkarte hat, gewinnt</li>
     *   <li>bei Gleichstand zählt die Summe der abgelegten Karten</li>
     *   <li>ist es dann immer noch gleich, gewinnen alle, die gleichauf sind</li>
     * </ul>
     *
     * @return Liste der Gewinner
     */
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
