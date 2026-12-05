package websocket.commands;

public class JoinGameCommand extends UserGameCommand{

    boolean isPlaying;

    public JoinGameCommand(CommandType commandType, String authToken, Integer gameID, boolean isPlaying) {
        super(commandType, authToken, gameID);
        this.isPlaying = isPlaying;
    }

    public boolean isPlaying() {
        return isPlaying;
    }
}
