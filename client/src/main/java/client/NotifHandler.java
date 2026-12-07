package client;

import websocket.messages.ServerMessage;

public interface NotifHandler {
    void notify(ServerMessage notification);

    void setTeam(String color);
}
