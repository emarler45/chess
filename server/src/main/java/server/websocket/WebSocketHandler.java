package server.websocket;

import com.google.gson.Gson;
import dataaccess.DataAccessException;
import io.javalin.websocket.*;
import org.eclipse.jetty.websocket.api.Session;
import org.jetbrains.annotations.NotNull;
import service.ChessService;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    ConnectionHandler connHandler = new ConnectionHandler();
    ChessService service;

    public WebSocketHandler() throws Exception{
        try {
            service = new ChessService();
        } catch (DataAccessException e) {
            throw new Exception(e);
        }
    }

    @Override
    public void handleClose(@NotNull WsCloseContext wsCloseContext) throws Exception {
        System.out.println("Connection closed");
        leave(wsCloseContext.session);
    }

    @Override
    public void handleConnect(@NotNull WsConnectContext wsConnectContext) throws Exception {
        System.out.println("Websocket connected");
        wsConnectContext.enableAutomaticPings();
    }

    @Override
    public void handleMessage(@NotNull WsMessageContext wsMessageContext) throws Exception {
        UserGameCommand cmd = new Gson().fromJson(wsMessageContext.message(), UserGameCommand.class);
        var session = wsMessageContext.session;
        switch (cmd.getCommandType()){
            case CONNECT -> connect(session, cmd.getAuthToken());
            case LEAVE -> leave(session);
            case RESIGN -> resign();
            case MAKE_MOVE -> makeMove(new Gson().fromJson(wsMessageContext.message(), MakeMoveCommand.class));
        }
    }

    private void connect(Session session, String token) throws Exception {
        String username = service.getUsername(token);
        connHandler.add(session, username);
        String notif = "%s has joined the game.".formatted(username);
        ServerMessage joinNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, notif);
        connHandler.announce(session, joinNotif);
    }

    private void leave(Session session){

    }

    private void resign(){}

    private void makeMove(MakeMoveCommand moveCmd){

    }
}
