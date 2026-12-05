package client;

import model.*;

public class ChessRemote {

    private final ServerFacade facade;
    private final WebSocketFacade wsFacade;

    public ChessRemote(String connectionURL, NotifHandler NotifReceiver){
        facade = new ServerFacade(connectionURL);
        wsFacade = new WebSocketFacade(connectionURL, NotifReceiver);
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
        wsFacade.connectToGame(token, gameID);
    }

    public CreateGameResult createGame(String token, String name){
        return facade.createGame(token, name);
    }

    public void observeGame(String token, int gameID){
        wsFacade.connectToGame(token, gameID);
    }

}
