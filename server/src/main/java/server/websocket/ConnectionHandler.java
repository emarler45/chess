package server.websocket;

import com.google.gson.Gson;
import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionHandler {
    private final Map<Session, String> connections = new ConcurrentHashMap<>();

    public void add(Session session, String username){
        connections.put(session, username);
    }

    public void remove(Session session){
        connections.remove(session);
    }

    public void announce(ServerMessage message){
        announce(null, message);
    }

    public void announce(Session exclude, ServerMessage message){
        String notifJson = message.toJson();
        for (Session conn : connections.keySet()){
            if (conn.equals(exclude)){
                continue;
            }
            try {
                conn.getRemote().sendString(notifJson);
            } catch (IOException e){
                connections.remove(conn);
            }
        }
    }

    public void messageOne(Session session, ServerMessage message){
        String notifJson = message.toJson();
        try {
            session.getRemote().sendString(notifJson);
        } catch (IOException e){
            connections.remove(session);
        }
    }

    public String getUsername(Session session){
        return connections.get(session);
    }
}
