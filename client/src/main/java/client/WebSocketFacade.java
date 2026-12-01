package client;

import jakarta.websocket.Endpoint;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.Session;

public class WebSocketFacade extends Endpoint {

    private final NotifHandler;
    private final Session;



    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
    }
}
