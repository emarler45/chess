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
import websocket.commands.*;
import websocket.messages.LoadGameMessage;
import websocket.messages.ServerMessage;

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
            case LEAVE -> leave(session);
            case RESIGN -> resign();
            case MAKE_MOVE -> makeMove(new Gson().fromJson(wsMessageContext.message(), MakeMoveCommand.class), session);
            default -> sendServerError("Unknown command received", session);
        }
    }

    private void connect(Session session, String token, int gameID, boolean isPlaying) {
        try {
            ChessService serve = new ChessService();
            String username = serve.getUsername(token);
            GameData data = serve.getGameData(gameID);
            connHandler.add(session, username);
            String color = (Objects.equals(data.whiteUsername(), username)) ? "WHITE" : "BLACK";
            String notif = (isPlaying) ? "%s has joined the game as %s.".formatted(username, color) : "%s is observing the game".formatted(username);
            ServerMessage joinNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, notif);
            connHandler.announce(session, joinNotif);
            LoadGameMessage sendGame = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, "Current game state: ", data.game());
            connHandler.messageOne(session, sendGame);
        } catch (Exception e){
            sendServerError(e.getMessage(), session);
        }
    }

    private void leave(Session session){

    }

    private void resign(){

    }

    private void makeMove(MakeMoveCommand moveCmd, Session session){
        try {
            ChessService serve = new ChessService();
            ChessGame.TeamColor actorTeam = moveCmd.getTeam();
            GameData currGameData = serve.getGameData(moveCmd.getGameID());
            ChessGame currGame = currGameData.game();
            ChessMove moveRequested = moveCmd.getMove();
            if (actorTeam != currGame.getBoard().getPiece(moveRequested.getStartPosition()).getTeamColor()){
                throw new InvalidMoveException("You cannot move an opponent's piece!");
            }
            String username = serve.getUsername(moveCmd.getAuthToken());
            currGame.makeMove(moveRequested);
            serve.updateGame(new GameData(currGameData.whiteUsername(), currGameData.blackUsername(), currGameData.gameID(), currGameData.gameName(), currGame));
            String startString = moveRequested.getStartPosition().toUserString();
            String endString = moveRequested.getEndPosition().toUserString();
            LoadGameMessage loadMsg = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, "%s (%s) made move %s to %s".formatted(username, actorTeam, startString, endString), currGame);
            connHandler.announce(loadMsg);
            ChessGame.TeamColor enemyColor = (actorTeam == ChessGame.TeamColor.WHITE) ? ChessGame.TeamColor.BLACK : ChessGame.TeamColor.WHITE;
            handleGameConditions(currGame, enemyColor);
        } catch (Exception e){
            sendServerError(e.getMessage(), session);
        }
    }

    private void handleGameConditions(ChessGame game, ChessGame.TeamColor color){
        if (game.isInStalemate(color)) {
            ServerMessage stalemateNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, "The game is in stalemate. Resign to end.");
            connHandler.announce(stalemateNotif);
        } else if (game.isInCheckmate(color)){
            ServerMessage checkmateNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, "%s is in checkmate! The game is over.".formatted(enemyColor));
            connHandler.announce(checkmateNotif);
            // kick all from game
        } else if (game.isInCheck(color)){
            ServerMessage checkNotif = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, "%s is in check!".formatted(enemyColor));
            connHandler.announce(checkNotif);
        }
    }

    private void sendServerError(String message, Session session){
        ServerMessage errMsg = new ServerMessage(ServerMessage.ServerMessageType.ERROR, message);
        connHandler.messageOne(session, errMsg);
    }
}
