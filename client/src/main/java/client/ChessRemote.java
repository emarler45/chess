package client;

import chess.ChessMove;
import chess.ChessPosition;
import model.*;

public class ChessRemote {

    private final ServerFacade facade;
    private WebSocketFacade wsFacade;
    private final String connUrl;
    private final ConsoleWriter notifHandler;

    public ChessRemote(String connectionURL, ConsoleWriter notifReceiver){
        facade = new ServerFacade(connectionURL);
        connUrl = connectionURL;
        notifHandler = notifReceiver;
    }

    public LoginResult login(String username, String password){
        return facade.login(username, password);
    }

    public void logout(String authToken){
        facade.logout(authToken);
    }

    public ListGamesResult listGames(String authToken){
        return facade.listGames(authToken);
    }

    public RegisterResult register(String username, String password, String email){
        return facade.register(username, password, email);
    }

    public void delete(){
        facade.delete();
    }

    public void joinGame(String token, int gameID, String color){
        facade.joinGame(token, gameID, color);
        wsFacade = new WebSocketFacade(connUrl, notifHandler);
        notifHandler.setTeam(color);
        wsFacade.connectToGame(token, gameID);
    }

    public CreateGameResult createGame(String token, String name){
        return facade.createGame(token, name);
    }

    public void observeGame(String token, String username, int gameID){
        wsFacade = new WebSocketFacade(connUrl, notifHandler);
        wsFacade.observeGame(token, gameID);
        notifHandler.setTeam("WHITE");
    }

    public void redrawBoard(){
        notifHandler.redrawBoard();
    }

    public void showMoves(ChessPosition toMovePos) {
        notifHandler.drawHighlightedBoard(toMovePos);
    }

    public void makeMove(String token, int gameID, ChessMove moveToMake, String team) {
        wsFacade.makeMove(moveToMake, token, gameID, team);
    }

    public void resignGame(String authToken, int gameID) {
        wsFacade.resignGame(authToken, gameID);
    }

    public void leaveGame(String token, int gameID){
        wsFacade.leaveGame(token, gameID);
    }
}
