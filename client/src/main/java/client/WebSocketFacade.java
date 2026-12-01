package client;

import chess.ChessMove;
import client.exceptions.ResponseException;
import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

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
                notifHandler.notify(serverMsg);
            });
        } catch (DeploymentException | IOException | URISyntaxException e) {
            throw new ResponseException("Websocket connection could not be established");
        }
    }

    public void connectToGame(String token, int gameID){
        makeAndSendCommand(UserGameCommand.CommandType.CONNECT, token, gameID);
    }

    public void resignGame(String token, int gameID){
        makeAndSendCommand(UserGameCommand.CommandType.RESIGN, token, gameID);
    }

    public void leaveGame(String token, int gameID){
        makeAndSendCommand(UserGameCommand.CommandType.LEAVE, token, gameID);
    }

    public void makeAndSendCommand(UserGameCommand.CommandType type, String token, int gameID){
        try {
            UserGameCommand userCmd = new UserGameCommand(type, token, gameID);
            session.getBasicRemote().sendText(srlzr.toJson(userCmd));
        } catch (IOException e) {
            throw new ResponseException(e.getMessage());
        }
    }

    public void makeMove(ChessMove move, String token, int gameID) {
        try {
            MakeMoveCommand userCmd = new MakeMoveCommand(UserGameCommand.CommandType.MAKE_MOVE, token, gameID, move);
            session.getBasicRemote().sendText(srlzr.toJson(userCmd));
        } catch (IOException e) {
            throw new ResponseException(e.getMessage());
        }
    }


    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
    }
}
