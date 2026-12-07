package client;

import chess.ChessMove;
import client.exceptions.ResponseException;
import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.*;
import websocket.messages.*;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

public class WebSocketFacade extends Endpoint {

    private final NotifHandler notifHandler;
    private final Session session;
    private final Gson srlzr = new Gson();

    public WebSocketFacade(String url, NotifHandler handler){
        try {
            url = url.replace("http", "ws");
            URI socketURI = new URI(url + "/ws");
            this.notifHandler = handler;
            WebSocketContainer wsContainer = ContainerProvider.getWebSocketContainer();
            this.session = wsContainer.connectToServer(this, socketURI);

            this.session.addMessageHandler(String.class, message -> {
                ServerMessage serverMsg = new Gson().fromJson(message, ServerMessage.class);
                if (serverMsg.getServerMessageType() == ServerMessage.ServerMessageType.LOAD_GAME){
                    LoadGameMessage loadMsg = new Gson().fromJson(message, LoadGameMessage.class);
                    notifHandler.notify(loadMsg);
                } else {
                    notifHandler.notify(serverMsg);
                }
            });
        } catch (DeploymentException | IOException | URISyntaxException e) {
            throw new ResponseException("Websocket connection could not be established");
        }
    }

    public void connectToGame(String token, int gameID){
        makeAndSendCommand(UserGameCommand.CommandType.CONNECT, token, gameID, true, null, null);
    }

    public void observeGame(String token, int gameID){
        makeAndSendCommand(UserGameCommand.CommandType.CONNECT, token, gameID, false, null, null);
    }

    public void resignGame(String token, int gameID){
        makeAndSendCommand(UserGameCommand.CommandType.RESIGN, token, gameID, false, null, null);
    }

    public void leaveGame(String token, int gameID){
        makeAndSendCommand(UserGameCommand.CommandType.LEAVE, token, gameID, false, null, null);
    }

    public void makeMove(ChessMove move, String token, int gameID, String team) {
        makeAndSendCommand(UserGameCommand.CommandType.MAKE_MOVE, token, gameID, true, move, team);
    }

    public void makeAndSendCommand(UserGameCommand.CommandType type, String token, int gameID, boolean isPlaying, ChessMove move, String team){
        try {
            UserGameCommand userCmd;
            switch (type){
                case CONNECT -> userCmd = new JoinGameCommand(type, token, gameID, isPlaying);
                case MAKE_MOVE -> userCmd = new MakeMoveCommand(UserGameCommand.CommandType.MAKE_MOVE, token, gameID, move, team);
                default -> userCmd = new UserGameCommand(type, token, gameID);
            }
            session.getBasicRemote().sendText(new Gson().toJson(userCmd));
        } catch (IOException e) {
            throw new ResponseException("Failure to send command:" + e.getMessage());
        } catch (Exception e) {
            throw new ResponseException("Server failure.");
        }
    }



    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
    }
}
