package client;

import chess.*;
import ui.ChessClientOutput;
import ui.EscapeSequences;

public class ClientMain {
    public static void main(String[] args) {
        ConsoleWriter writer = new ConsoleWriter(new ChessClientOutput());
        ChessRemote remote = new ChessRemote("http://localhost:8080", writer);
        ChessClient client = new ChessClient(remote);
        client.run();
    }
}
