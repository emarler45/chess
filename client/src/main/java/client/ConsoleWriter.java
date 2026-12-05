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
            case ERROR -> {
                printError(notification.getMessage());
                printPrompt();
            }
            case NOTIFICATION -> {
                printNotification(notification.getMessage());
                printPrompt();
            }
        }
    }

    public void printError(String errorMessage) {
        printline("");
        printline(EscapeSequences.SET_TEXT_COLOR_RED + errorMessage + EscapeSequences.RESET_TEXT_COLOR);
    }

    public void printNotification(String notifMessage){
        printline("");
        printline(EscapeSequences.SET_TEXT_COLOR_BLUE + "### " + notifMessage + EscapeSequences.RESET_TEXT_COLOR);
    }

    public void printWarning(String warnMessage){
        printline("");
        printline(EscapeSequences.SET_TEXT_COLOR_YELLOW + "!!!" + warnMessage + EscapeSequences.RESET_TEXT_COLOR);
    }

    public void printPrompt() {
        print(EscapeSequences.SET_TEXT_COLOR_BLUE +  ">>>" + EscapeSequences.RESET_TEXT_COLOR + " ");
    }

    public void printPrompt(String name) {
        print(name + " " + EscapeSequences.SET_TEXT_COLOR_BLUE +  ">>>" + EscapeSequences.RESET_TEXT_COLOR + " ");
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
