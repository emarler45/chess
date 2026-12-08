package websocket.messages;

public class ServerErrorMessage extends ServerMessage{

    String errorMessage;

    public ServerErrorMessage(ServerMessageType type, String msg) {
        super(type, null);
        errorMessage = msg;
    }
}
