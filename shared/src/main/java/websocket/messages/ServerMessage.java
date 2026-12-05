package websocket.messages;

import com.google.gson.Gson;

import java.util.Objects;

/**
 * Represents a Message the server can send through a WebSocket
 * <p>
 * Note: You can add to this class, but you should not alter the existing
 * methods.
 */
public class ServerMessage {

    private static final Gson srlzr = new Gson();
    ServerMessageType serverMessageType;
    String message;

    public enum ServerMessageType {
        LOAD_GAME,
        ERROR,
        NOTIFICATION
    }

    public ServerMessage(ServerMessageType type, String msg) {
        this.serverMessageType = type;
        this.message = msg;
    }

    public String getMessage(){
        return this.message;
    }

    public ServerMessageType getServerMessageType() {
        return this.serverMessageType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ServerMessage that)) {
            return false;
        }
        return getServerMessageType() == that.getServerMessageType();
    }

    public String toJson(){
        return srlzr.toJson(this);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getServerMessageType());
    }
}
