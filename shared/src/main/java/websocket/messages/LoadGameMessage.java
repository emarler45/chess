package websocket.messages;

import chess.ChessGame;

public class LoadGameMessage extends ServerMessage{

    ChessGame game;

    public LoadGameMessage(ServerMessageType type, String msg, ChessGame game) {
        super(type, msg);
        this.game = game;
    }

    public ChessGame getGame(){
        return this.game;
    }
}
