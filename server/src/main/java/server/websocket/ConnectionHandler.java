package server.websocket;

import com.google.gson.Gson;
import org.eclipse.jetty.websocket.api.Session;
import service.UnauthorizedException;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionHandler {
    private final Map<Integer, Map<Session, String>> connections = new ConcurrentHashMap<>();

    public void add(Session session, String username, int gameID){
        if (connections.containsKey(gameID)){
            connections.get(gameID).put(session, username);
        } else {
            Map<Session, String> newGame = new HashMap<>();
            newGame.put(session, username);
            connections.put(gameID, newGame);
        }
    }

    public void remove(Session session, int gameID){
        connections.get(gameID).remove(session);
        if (connections.get(gameID).isEmpty()){
            connections.remove(gameID);
        }
    }

    public void announce(ServerMessage message, int gameID){
        announce(null, message, gameID);
    }

    public void announce(Session exclude, ServerMessage message, int gameID){
        Map<Session, String> connectionsToGame = connections.get(gameID);
        String notifJson = message.toJson();
        for (Session conn : connectionsToGame.keySet()){
            if (conn.equals(exclude)){
                continue;
            }
            try {
                conn.getRemote().sendString(notifJson);
            } catch (IOException e){
                connectionsToGame.remove(conn);
            }
        }
    }

    public int findSessionGameID(Session session) {
        for (int gameID : connections.keySet()){
            Map<Session, String> currGame = connections.get(gameID);
            for (Session user : currGame.keySet()){
                if (session == user){
                    return gameID;
                }
            }
        }
        return 0;
    }

    public void messageOne(Session session, ServerMessage message, int gameID){
        String notifJson = message.toJson();
        try {
            session.getRemote().sendString(notifJson);
        } catch (IOException e){
            connections.get(gameID).remove(session);
        }
    }

    public String getUsername(Session session, int gameID){
        return connections.get(gameID).get(session);
    }
}
