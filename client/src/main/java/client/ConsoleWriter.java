package client;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPosition;
import ui.BoardRenderer;
import ui.ChessClientOutput;
import ui.EscapeSequences;
import websocket.messages.*;

import java.util.ArrayList;
import java.util.Collection;

public class ConsoleWriter implements NotifHandler{

    private BoardRenderer renderer;
    private final ChessClientOutput out;
    private ChessGame currGameState;
    private ChessGame.TeamColor team;

    public ConsoleWriter(ChessClientOutput out){
        this.out = out;
    }


    @Override
    public void notify(ServerMessage notification) {
        switch (notification.getServerMessageType()){
            case ERROR -> {
                printError(notification.getMessage());
                printPrompt();
            }
            case NOTIFICATION -> {
                sortNotification(notification.getMessage());
                printPrompt();
            }
            case LOAD_GAME -> {
                loadGame((LoadGameMessage) notification);
                printPrompt();
            }
        }
    }

    private void sortNotification(String message) {
        if (message.contains("check") || message.contains("mate")){
            printWarning(message);
        } else {
            printNotification(message);
        }
    }

    public void printError(String errorMessage) {
        printline("");
        printline(EscapeSequences.SET_TEXT_COLOR_RED + errorMessage + EscapeSequences.RESET_TEXT_COLOR);
    }

    public void printNotification(String notifMessage){
        printline("");
        printline(EscapeSequences.SET_TEXT_COLOR_BLUE + "### " + notifMessage + EscapeSequences.RESET_TEXT_COLOR);
    }

    public void printWarning(String warnMessage){
        printline("");
        printline(EscapeSequences.SET_TEXT_COLOR_YELLOW + "!!!" + warnMessage + EscapeSequences.RESET_TEXT_COLOR);
    }

    public void loadGame(LoadGameMessage loadMsg){
        currGameState = loadMsg.getGame();
        String currBoard = renderer.renderBoard(currGameState.getBoard(), null);
        print(loadMsg.getMessage() + "\n" + currBoard);
    }

    public void redrawBoard(){
        print(renderer.renderBoard(currGameState.getBoard(), null));
    }

    public void drawHighlightedBoard(ChessPosition position){
        Collection<ChessMove> targetSquares = currGameState.validMoves(position);
        ArrayList<ChessPosition> squaresToHighlight = new ArrayList<>();
        for (ChessMove move : targetSquares){
            squaresToHighlight.add(move.getEndPosition());
        }
        squaresToHighlight.add(position);
        print(renderer.renderBoard(currGameState.getBoard(), squaresToHighlight));
    }

    public void printPrompt() {
        print(EscapeSequences.SET_TEXT_COLOR_BLUE +  ">>>" + EscapeSequences.RESET_TEXT_COLOR + " ");
    }

    public void printPrompt(String name) {
        print(name + " " + EscapeSequences.SET_TEXT_COLOR_BLUE +  ">>>" + EscapeSequences.RESET_TEXT_COLOR + " ");
    }

    public void printGreet() {
        printline("Welcome to ekm45's chess game!");
    }

    public void printBye(){
        printline("Goodbye!");
    }

    public synchronized void printline(String msg){
        out.printline(msg);
    }

    public synchronized void print(String msg){
        out.print(msg);
    }

    @Override
    public void setTeam(String colorString){
        ChessGame.TeamColor color = ChessGame.TeamColor.valueOf(colorString);
        team = color;
        renderer = new BoardRenderer(color);
    }
}
