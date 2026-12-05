package server.websocket;

import chess.ChessGame;
import com.google.gson.Gson;
import io.javalin.websocket.*;
import org.eclipse.jetty.websocket.api.Session;
import org.jetbrains.annotations.NotNull;
import service.ChessService;
import websocket.commands.*;
import websocket.messages.ServerMessage;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    ConnectionHandler connHandler = new ConnectionHandler();
    public WebSocketHandler() {
    }

    @Override
    public void handleClose(@NotNull WsCloseContext wsCloseContext) {
        System.out.println("Connection closed");
        leave(wsCloseContext.session);
    }

    @Override
    public void handleConnect(@NotNull WsConnectContext wsConnectContext) {
        System.out.println("Websocket connected");
        wsConnectContext.enableAutomaticPings();
    }

    @Override
    public void handleMessage(@NotNull WsMessageContext wsMessageContext) {
        System.out.println("Message received");
        UserGameCommand cmd = new Gson().fromJson(wsMessageContext.message(), UserGameCommand.class);
        var session = wsMessageContext.session;
        switch (cmd.getCommandType()) {
            case CONNECT -> {
                JoinGameCommand newCmd = new Gson().fromJson(wsMessageContext.message(), JoinGameCommand.class);
                connect(session, cmd.getAuthToken(), newCmd.getGameID(), newCmd.isPlaying());
            }
            case LEAVE -> leave(session);
            case RESIGN -> resign();
            case MAKE_MOVE -> makeMove(new Gson().fromJson(wsMessageContext.message(), MakeMoveCommand.class));
            default -> sendServerError("Unknown command received", session);
        }
    }

    private void connect(Session session, String token, int gameID, boolean isPlaying) {
        try {
            ChessService serve = new ChessService();
            String username = serve.getUsername(token);
            ChessGame game = serve.getGame(gameID);
            connHandler.add(session, username);
            String notif = "%s has joined the game.".formatted(username);
            ServerMessage joinNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, notif);
            connHandler.announce(session, joinNotif);
        } catch (Exception e){
            sendServerError(e.getMessage(), session);
        }
    }

    private void leave(Session session){

    }

    private void resign(){}

    private void makeMove(MakeMoveCommand moveCmd){

    }

    private void sendServerError(String message, Session session){
        ServerMessage errMsg = new ServerMessage(ServerMessage.ServerMessageType.ERROR, message);
        connHandler.messageOne(session, errMsg);
    }
}
