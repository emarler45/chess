package client;

import ui.ChessClientOutput;
import ui.EscapeSequences;
import websocket.messages.ServerMessage;

public class ConsoleWriter implements NotifHandler{

    private final ChessClientOutput out;

    public ConsoleWriter(ChessClientOutput out){
        this.out = out;
    }


    @Override
    public void notify(ServerMessage notification) {
        switch (notification.getServerMessageType()){
            case ERROR -> printError(notification.getMessage());
            case NOTIFICATION -> printNotification(notification.getMessage());
        }
    }

    public void printError(String errorMessage) {
        printline(EscapeSequences.SET_TEXT_COLOR_RED + errorMessage + EscapeSequences.RESET_TEXT_COLOR);
    }

    public void printNotification(String notifMessage){
        printline(EscapeSequences.SET_TEXT_COLOR_BLUE + "#" + notifMessage + EscapeSequences.RESET_TEXT_COLOR);
    }

    public void printWarning(String warnMessage){
        printline(EscapeSequences.SET_TEXT_COLOR_YELLOW + "!!!" + warnMessage + EscapeSequences.RESET_TEXT_COLOR);
    }

    public void printPrompt(String name) {
        String msg = name + " " + EscapeSequences.SET_TEXT_COLOR_BLUE +  ">>>" + EscapeSequences.RESET_TEXT_COLOR + " " ;
        print(msg);
    }

    public void printGreet() {
        printline("Welcome to ekm45's chess game!");
    }

    public void printBye(){
        printline("Goodbye!");
    }

    public synchronized void printline(String msg){
        out.printline(msg);
    }

    public synchronized void print(String msg){
        out.print(msg);
    }
}
