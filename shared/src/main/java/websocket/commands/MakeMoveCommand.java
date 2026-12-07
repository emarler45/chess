package websocket.commands;

import chess.ChessGame;
import chess.ChessMove;

public class MakeMoveCommand extends UserGameCommand{

    ChessMove move;
    ChessGame.TeamColor team;

    public MakeMoveCommand(CommandType commandType, String authToken, Integer gameID, ChessMove move, String team) {
        super(commandType, authToken, gameID);
        this.move = move;
        this.team = ChessGame.TeamColor.valueOf(team);
    }

    public ChessMove getMove(){
        return move;
    }

    public ChessGame.TeamColor getTeam(){
        return team;
    }
}
