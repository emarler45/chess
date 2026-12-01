package server.websocket;

import com.google.gson.Gson;
import io.javalin.websocket.*;
import org.eclipse.jetty.websocket.api.Session;
import org.jetbrains.annotations.NotNull;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    ConnectionHandler connHandler = new ConnectionHandler();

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

    private void connect(Session session, String token){

    }

    private void leave(Session session){

    }

    private void resign(){}

    private void makeMove(MakeMoveCommand moveCmd){

    }
}
