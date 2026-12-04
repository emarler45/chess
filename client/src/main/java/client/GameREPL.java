package client;

import chess.*;
import client.exceptions.ResponseException;
import ui.BoardRenderer;
import ui.ChessClientOutput;
import ui.EscapeSequences;

import java.util.*;

public class GameREPL extends Repl {


//    private final Integer gameID;
//    private final ServerFacade facade;
    private final String username;
    private final String authToken;
    private ChessGame.TeamColor userTeam;
    private ChessGame game = new ChessGame();
    private final WebSocketFacade wsFacade;
    private final BoardRenderer renderer = new BoardRenderer(null);
    private boolean isPlayer = true;

    public GameREPL(ChessClientOutput out, String team, String username, String token, int gameID, String serverUrl){
        super(out);
        this.username = username;
        authToken = token;
        if (team != null){
        userTeam = ChessGame.TeamColor.valueOf(team);
        } else {
            userTeam = ChessGame.TeamColor.WHITE;
            isPlayer = false;
        }
        wsFacade = new WebSocketFacade();
        wsFacade.connectToGame(authToken, gameID);
    }

    public String doREPL() {
        super.out.print(getPrompt()); //TODO: refactor to client
        String input = scanner.nextLine();
        return eval(input);
    }


    private String eval(String input) {
        try {
            String[] tokens = input.toLowerCase().split(" ");
            String cmd = (tokens.length > 0) ? tokens[0] : "help";
            String[] params = Arrays.copyOfRange(tokens, 1, tokens.length);
            return switch (cmd) {
                case "help" -> displayHelp();
                case "redraw" -> redrawBoard();
                case "leave" -> leaveGame();
                case "move" -> makeMove(params);
                case "resign" -> resignGame();
                case "moves" -> showMoves(params);
                default -> "Command not recognized. Use 'help' to see commands.";
            };
        } catch (Exception e) {
            throw new ResponseException(e.getMessage());
        }
    }

    private String makeMove(String... move) {
        return "";
    }

    private ChessPosition convertInputToPosition(String input){
        input = input.toLowerCase();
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
        Collection<ChessMove> targetSquares = game.validMoves(toMovePos);
        ArrayList<ChessPosition> squaresToHighlight = new ArrayList<>();
        for (ChessMove move : targetSquares){
            squaresToHighlight.add(move.getEndPosition());
        }
        squaresToHighlight.add(toMovePos);
        return renderer.renderBoard(game.getBoard(), squaresToHighlight);
    }

    private String redrawBoard() {
        return renderer.renderBoard(game.getBoard(), null);
    }

    private String leaveGame() {
        return "";
    }

    private String resignGame() {
        return "";
    }

    private String displayHelp() {
        return """
                Possible commands:
                help
                redraw
                leave
                move <starting position> <ending position>
                resign
                moves <starting position>
                
                positions should be formatted as <letter><number>, e.g. a1 or h8
                """;
    }

    public String getPrompt() {
        return "[game] " + EscapeSequences.SET_TEXT_COLOR_BLUE +  ">>>" + EscapeSequences.RESET_TEXT_COLOR + " " ;
    }
}
