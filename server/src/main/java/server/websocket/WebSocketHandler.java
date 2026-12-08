package server.websocket;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import io.javalin.websocket.*;
import model.GameData;
import org.eclipse.jetty.websocket.api.Session;
import org.jetbrains.annotations.NotNull;
import service.ChessService;
import service.UnauthorizedException;
import websocket.commands.*;
import websocket.messages.LoadGameMessage;
import websocket.messages.ServerErrorMessage;
import websocket.messages.ServerMessage;

import java.util.ArrayList;
import java.util.Objects;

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
            case LEAVE -> {
                leave(session);
            }
            case RESIGN -> resign(session, cmd);
            case MAKE_MOVE -> makeMove(new Gson().fromJson(wsMessageContext.message(), MakeMoveCommand.class), session);
            default -> sendServerError("Unknown command received", session, cmd.getGameID());
        }
    }

    private void connect(Session session, String token, int gameID, boolean isPlaying) {
        try {
            ChessService serve = new ChessService();
            String username = serve.getUsername(token);
            GameData data = serve.getGameData(gameID);
            connHandler.add(session, username, gameID);
            String color = (Objects.equals(data.whiteUsername(), username)) ? "WHITE" : "BLACK";
            String notif = (isPlaying) ? "%s has joined the game as %s.".formatted(username, color) : "%s is observing the game".formatted(username);
            ServerMessage joinNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, notif);
            connHandler.announce(session, joinNotif, gameID);
            LoadGameMessage sendGame = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, null, data.game());
            connHandler.messageOne(session, sendGame,gameID);
        } catch (Exception e){
            sendServerError(e.getMessage(), session, gameID);
        }
    }

    private void leave(Session session) {
        try {
            ChessService serve = new ChessService();
            int gameID = connHandler.findSessionGameID(session);
            String leaveUser = connHandler.getUsername(session, gameID);
            ArrayList<GameData> games = serve.getGames(leaveUser);
            for (GameData data : games){
                if (Objects.equals(data.whiteUsername(), leaveUser)) {
                    serve.updateGame(new GameData(null, data.blackUsername(), data.gameID(), data.gameName(), data.game()));
                } else {
                    serve.updateGame(new GameData(data.whiteUsername(), null, data.gameID(), data.gameName(), data.game()));
                }
            }
            connHandler.remove(session, gameID);
            ServerMessage leaveNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, "%s has disconnected.".formatted(leaveUser));
            connHandler.announce(leaveNotif, gameID);
        } catch (Exception e) {
            sendServerError(e.getMessage(), session, connHandler.findSessionGameID(session));
        }
    }

    private void resign(Session session, UserGameCommand cmd){
        try {
            ChessService serve = new ChessService();
            String username = serve.getUsername(cmd.getAuthToken());
            GameData data = serve.getGameData(cmd.getGameID());
            if (data.whiteUsername().equals(username) || data.blackUsername().equals(username)){
            String endMsg = getEndMsg(username, data);
            ServerMessage endNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, endMsg);
            connHandler.announce(endNotif, data.gameID());
            serve.deleteGame(data.gameID());
            } else {
                sendServerError("You are not a player!", session, data.gameID());
            }
        } catch (Exception e) {
            sendServerError(e.getMessage(), session, cmd.getGameID());
        }
    }

    private String getEndMsg(String username, GameData data) {
        String resignColor;
        String winColor;
        String resignName;
        String winName;
        if (username.equals(data.whiteUsername())){
            resignColor = "WHITE";
            winColor = "BLACK";
            resignName = data.whiteUsername();
            winName = data.blackUsername();
        } else {
            resignColor = "BLACK";
            winColor = "WHITE";
            resignName = data.blackUsername();
            winName = data.whiteUsername();
        }
        return "%s (%s) has resigned! %s (%s) wins!".formatted(resignName, resignColor, winName, winColor);
    }

    private void makeMove(MakeMoveCommand moveCmd, Session session){
        try {
            ChessService serve = new ChessService();
            String username = serve.getUsername(moveCmd.getAuthToken());
            GameData currGameData = serve.getGameData(moveCmd.getGameID());
            ChessGame.TeamColor actorTeam = getActorTeam(moveCmd, currGameData, username);
            ChessGame currGame = currGameData.game();
            ChessMove moveRequested = moveCmd.getMove();
            if (actorTeam != currGame.getBoard().getPiece(moveRequested.getStartPosition()).getTeamColor()){
                throw new InvalidMoveException("You cannot move an opponent's piece!");
            }
            currGame.makeMove(moveRequested);
            serve.updateGame(new GameData(currGameData.whiteUsername(), currGameData.blackUsername(), currGameData.gameID(), currGameData.gameName(), currGame));
            String startString = moveRequested.getStartPosition().toUserString();
            String endString = moveRequested.getEndPosition().toUserString();
            LoadGameMessage loadMsg = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, null, currGame);
            connHandler.announce(loadMsg, currGameData.gameID());
            ServerMessage moveNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, "%s (%s) made move %s to %s".formatted(username, actorTeam, startString, endString));
            connHandler.announce(session, moveNotif, currGameData.gameID());
            ChessGame.TeamColor enemyColor = (actorTeam == ChessGame.TeamColor.WHITE) ? ChessGame.TeamColor.BLACK : ChessGame.TeamColor.WHITE;
            handleGameConditions(currGame, enemyColor, serve, currGameData.gameID());
        } catch (Exception e){
            sendServerError(e.getMessage(), session, moveCmd.getGameID());
        }
    }

    private ChessGame.TeamColor getActorTeam(MakeMoveCommand moveCmd, GameData currGameData, String username) {
        ChessGame.TeamColor actorTeam;
        if (moveCmd.getTeam() == null){
            if (currGameData.whiteUsername().equals(username)){
                actorTeam = ChessGame.TeamColor.WHITE;
            } else if (currGameData.blackUsername().equals(username)){
                actorTeam = ChessGame.TeamColor.BLACK;
            } else {
                throw new IllegalArgumentException("Invalid Token.");
            }
        } else {
            actorTeam = moveCmd.getTeam();
        }
        return actorTeam;
    }

    private void handleGameConditions(ChessGame game, ChessGame.TeamColor color, ChessService serve, int gameID) throws Exception{
        if (game.isInStalemate(color)) {
            ServerMessage stalemateNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, "The game is in stalemate. Resign to end.");
            connHandler.announce(stalemateNotif, gameID);
            serve.deleteGame(gameID);
        } else if (game.isInCheckmate(color)){
            ServerMessage checkmateNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, "%s is in checkmate! The game is over.".formatted(color));
            connHandler.announce(checkmateNotif, gameID);
            serve.deleteGame(gameID);
        } else if (game.isInCheck(color)){
            ServerMessage checkNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, "%s is in check!".formatted(color));
            connHandler.announce(checkNotif, gameID);
        }
    }

    private void sendServerError(String message, Session session, int gameID){
        ServerMessage errMsg = new ServerErrorMessage(ServerMessage.ServerMessageType.ERROR, "Error: " + message);
        connHandler.messageOne(session, errMsg, gameID);
    }
}
