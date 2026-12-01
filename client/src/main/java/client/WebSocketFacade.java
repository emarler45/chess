package client;

import client.exceptions.ResponseException;
import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

public class WebSocketFacade extends Endpoint {

    private final NotifHandler notifHandler;
    private final Session session;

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

    public void


    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
    }
}
