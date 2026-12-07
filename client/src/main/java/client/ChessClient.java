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
            ChessPosition startPos = new ChessPosition(move[0]);
            ChessPosition endPos = new ChessPosition(move[1]);
            ChessPiece.PieceType promoType = (move.length > 3) ? ChessPiece.PieceType.valueOf(move[2].toUpperCase()) : null;
            ChessMove moveToMake = new ChessMove(startPos, endPos, promoType);
            remote.makeMove(authToken, currGame, moveToMake, team);
        } catch (IllegalArgumentException e) {
            if (e.getMessage().contains("osition")){
                throw new ResponseException(e.getMessage());
            } else {
                throw new ResponseException("Please enter a full piece name for your promotion piece.");
            }
        }
        return "";
    }

    private String showMoves(String... position) {
        if (position.length < 1){
            throw new ResponseException("You must supply a position!");
        }
        ChessPosition toMovePos = new ChessPosition(position[0]);
        remote.showMoves(toMovePos);
        return "";
    }

    private String redrawBoard() {
        remote.redrawBoard();
        return "";
    }

    private String leaveGame() {
        assertInGame();
        remote.leaveGame(authToken, currGame);
        team = null;
        currGame = 0;
        currState = State.LOGGED_IN;
        return "";
    }

    private String resignGame() {
        assertPlayingGame();
        output.printline("Are you sure? Type 'resign' again to confirm.");
        String response = scanner.nextLine().toLowerCase();
        if (response.equals("resign")){
            remote.resignGame(authToken, currGame);
        }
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
