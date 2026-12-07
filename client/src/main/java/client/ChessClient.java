package client;

import chess.*;
import client.exceptions.*;
import model.*;
import ui.ChessClientOutput;
import ui.EscapeSequences;

import java.util.*;

public class ChessClient {

    private String currentUserName;
    private State currState = State.LOGGED_OUT;
    private String authToken;
    private int currGame;
    private String team;
    private final ChessRemote remote;
    public Scanner scanner = new Scanner(System.in);
    private final ConsoleWriter output;


    public ChessClient(ChessRemote remote, String outKind){
        this.remote = remote;
        output = new ConsoleWriter(new ChessClientOutput(outKind));
    }

    public ChessClient(ChessRemote remote){
        this.remote = remote;
        output = new ConsoleWriter(new ChessClientOutput());
    }

    public void run() {
        output.printGreet();
        output.printline(help());
        while (currState != State.QUIT) {
            output.printPrompt((currentUserName != null) ? currentUserName : "");
            String input = scanner.nextLine();
            eval(input);
        }
        output.printBye();
    }

    private void eval(String input){
        try {
            String[] tokens = input.toLowerCase().split(" ");
            String cmd = (tokens.length > 0) ? tokens[0] : "help";
            String[] params = Arrays.copyOfRange(tokens, 1, tokens.length);
            String result = switch (cmd) {
                case "help" -> help();

                case "login" -> login(params);
                case "register" -> register(params);
                case "delete" -> deleteGames();
                case "quit" -> quit();

                case "logout" -> logout();
                case "list" -> listGames();
                case "join" -> joinGame(params);
                case "observe" -> watchGame(params);
                case "create" -> createGame(params);

                case "redraw" -> redrawBoard();
                case "leave" -> leaveGame();
                case "move" -> makeMove(params);
                case "resign" -> resignGame();
                case "moves" -> showMoves(params);

                default -> "Command not recognized";
            };
            output.printline(result);
        } catch (ResponseException ex) {
            output.printError(ex.getMessage());
        }
    }

    private String login(String... params) throws ResponseException{
        try {
            assertLoggedOut();
            assertCorrectLength(2, params.length);
            LoginResult result = remote.login(params[0], params[1]);
            currState = State.LOGGED_IN;
            this.authToken = result.authToken();
            this.currentUserName = result.username();
            return "Successfully logged in as %s".formatted(result.username());
        } catch (InvalidParametersException e) {
            throw new ResponseException(e.getMessage() + "login <username> <password>");
        }
    }

    private String register(String... params){
        try {
            assertLoggedOut();
            assertCorrectLength(3, params.length);
            RegisterResult result = remote.register(params[0], params[1], params[2]);
            this.authToken = result.authToken();
            this.currentUserName = result.username();
            currState = State.LOGGED_IN;
            return "Successful registered and logged in as %s".formatted(result.username());
        } catch (InvalidParametersException e) {
            throw new ResponseException(e.getMessage() + "register <username> <password> <email>\n" +
                    "The email must be valid.");
        }
    }

    private String logout(){
        assertLoggedIn();
        remote.logout(authToken);
        this.authToken = null;
        this.currentUserName = null;
        currState = State.LOGGED_OUT;
        return "Successfully logged out!";
    }

    private String deleteGames(){
        assertLoggedOut();
        remote.delete();
        return "Successfully cleared database!";
    }

    private String listGames(){
        assertLoggedIn();
        StringBuilder builder = new StringBuilder();
        ListGamesResult games = remote.listGames(authToken);
        builder.append("Available games:\n");
        for (GameInfo info : games.games()){
            String whitePlayer = (info.whiteUsername() == null) ? "" : info.whiteUsername();
            String blackPlayer = (info.blackUsername() == null) ? "" : info.blackUsername();
            String game = info.gameName() + "\n\t ID: %d".formatted(info.gameID()) +
                        "\n\t White Player: " + whitePlayer +
                        "\n\t Black Player: " + blackPlayer;
            builder.append(game).append("\n\n");
        }
        return builder.toString();
    }

    private String joinGame(String... params){
        try {
            assertLoggedIn();
            assertCorrectLength(2, params.length);
            int gameID = Integer.parseInt(params[0]);
            team =  params[1].toUpperCase();
            remote.joinGame(authToken, gameID, team);
            currState = State.PLAYING;
            currGame = gameID;
            return "Successfully joined game %d as %s".formatted(gameID, params[1].toUpperCase());
        } catch (NumberFormatException e) {
            throw new ResponseException("Game ID must be a number!");
        } catch (InvalidParametersException e) {
            throw new ResponseException(e.getMessage() + "join <ID> [WHITE|BLACK]");
        }
    }

    private String watchGame(String... params){
        try {
            assertLoggedIn();
            assertCorrectLength(1, params.length);
            int gameID = Integer.parseInt(params[0]);
//            gameREPL = new GameREPL(out, null, currentUserName, authToken, gameID, url);
            currState = State.OBSERVING;
            remote.observeGame(authToken, currentUserName, gameID);
            return "Observing game %d".formatted(gameID);
        } catch (InvalidParametersException e) {
            throw new ResponseException(e.getMessage() + "observe <ID>");
        } catch (NumberFormatException e) {
            throw new ResponseException("Game ID must be a number!");
        }
    }

    private String createGame(String... params){
        try {
            assertLoggedIn();
            assertCorrectLength(1, params.length);
            CreateGameResult result = remote.createGame(authToken, params[0]);
            return "Successfully created game %s with ID %d".formatted(params[0], result.gameID());
        } catch (InvalidParametersException e){
            throw new ResponseException(e.getMessage() + "create <name>");
        }
    }

    private String makeMove(String... move) {
        try {
            assertPlayingGame();
            assertCorrectLength(2, move.length);
            ChessPosition startPos = convertInputToPosition(move[0]);
            ChessPosition endPos = convertInputToPosition(move[1]);
            ChessPiece.PieceType promoType = (move.length > 3) ? ChessPiece.PieceType.valueOf(move[2].toUpperCase()) : null;
            ChessMove moveToMake = new ChessMove(startPos, endPos, promoType);
            remote.makeMove(authToken, currGame, moveToMake, team);
        } catch (IllegalArgumentException e) {
            throw new ResponseException("Please enter a full piece name for your promotion piece.");
        }
        return "";
    }

    private ChessPosition convertInputToPosition(String input){
        input = input.toLowerCase();
        try {
            assertCorrectLength(2, input.length());
        } catch (ResponseException e){
            throw new ResponseException("Move format is <letter><number>, e.g. a1");
        }
        HashMap<String, Integer> cols = new HashMap<>(Map.of(
                "a", 1, "b", 2, "c", 3,"d", 4,
                "e", 5, "f", 6, "g", 7, "h", 8));
        String colString = String.valueOf(input.charAt(0));
        if (!cols.containsKey(colString)){
            throw new ResponseException("The position %s is invalid!".formatted(input));
        }
        int col = cols.get(colString);
        int row = input.charAt(1) - '0';
        return new ChessPosition(row, col);
    }

    private String showMoves(String... position) {
        if (position.length < 1){
            throw new ResponseException("You must supply a position!");
        }
        ChessPosition toMovePos = convertInputToPosition(position[0]);
        remote.showMoves(toMovePos);
        return "";
    }

    private String redrawBoard() {
        remote.redrawBoard();
        return "";
    }

    private String leaveGame() {
        return "";
    }

    private String resignGame() {
        return "";
    }

    public String help(){
        return "These are the available commands:\n" + switch (currState){
            case LOGGED_OUT -> """
                    help
                    register <username> <password> <email>
                    login <username> <password>
                    quit
                    """;
            case LOGGED_IN -> """
                    help
                    list
                    join <gameID> <[WHITE|BLACK]> (case insensitive)
                    observe <gameID>
                    create <gameName>
                    """;
            case PLAYING -> """
                Possible commands:
                help
                redraw
                leave
                move <starting position> <ending position>
                resign
                moves <piece position>
                
                positions should be formatted as <letter><number>, e.g. a1 or h8
                """;
            case OBSERVING -> """
                    Possible commands:
                    help
                    redraw
                    leave
                    moves <piece position>
                    
                    positions should be formatted as <letter><number>, e.g. a1 or h8""";
            default -> null;
        };
    }

    private String quit(){
        if (currState == State.OBSERVING || currState == State.PLAYING){
            return "You must leave your game first!";
        }
        if (currState == State.LOGGED_IN){
            return "You must log out first!";
        }
        currState = State.QUIT;
        return "Quitting...";
    }

    private boolean isIncorrectState(State desiredState){
        return currState != desiredState;
    }

    private void assertInGame(){
        if (isIncorrectState(State.PLAYING) && isIncorrectState(State.OBSERVING)){
            throw new ResponseException("You are not in a game!");
        }
    }

    private void assertPlayingGame(){
        if (isIncorrectState(State.PLAYING)){
            throw new ResponseException("You are not playing a game!");
        }
    }

    private void assertLoggedIn(){
        if (isIncorrectState(State.LOGGED_IN)){
            throw new ResponseException("You are not logged in!");
        }
    }

    private void assertLoggedOut(){
        if (isIncorrectState(State.LOGGED_OUT)){
            throw new ResponseException("You are already logged in!");
        }
    }

    private void assertCorrectLength(int exp, int actual){
        if (actual < exp){
            throw new InvalidParametersException("Command format: ");
        }
    }

    public String getPrompt() {
        String name = (currState == State.LOGGED_IN) ? "[" + currentUserName + "]" : "[logged out]";
        return name + " " + EscapeSequences.SET_TEXT_COLOR_BLUE +  ">>>" + EscapeSequences.RESET_TEXT_COLOR + " " ;
    }
}
