package ui;

import chess.*;

import java.util.ArrayList;
import java.util.Objects;

public class BoardRenderer {

    ChessGame.TeamColor team;

    private static final String WHITE_LETTER_BORDER = EscapeSequences.SET_BG_COLOR_LIGHT_GREY +
            EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY + " # " +
            EscapeSequences.SET_TEXT_COLOR_BLACK + " a   b   c  d   e  f   g   h " +
            EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY + " # " +
            EscapeSequences.RESET_BG_COLOR + EscapeSequences.RESET_TEXT_COLOR + "\n";
    private static final String BLACK_LETTER_BORDER = EscapeSequences.SET_BG_COLOR_LIGHT_GREY +
            EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY + " # " +
            EscapeSequences.SET_TEXT_COLOR_BLACK + " h   g   f  e   d  c   b   a " +
            EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY + " # " +
            EscapeSequences.RESET_BG_COLOR + EscapeSequences.RESET_TEXT_COLOR + "\n";

    public BoardRenderer(ChessGame.TeamColor team){
        this.team = team;
    }

    public String renderBoard(ChessBoard board, ArrayList<ChessPosition> highlightedSquares){
        int startCol;
        int startRow;
        int step;
        boolean isDown;
        String letterBorder;
        String currSquareFormat = EscapeSequences.SET_BG_COLOR_WHITE + EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY;
        StringBuilder builder = new StringBuilder();
        if (team == ChessGame.TeamColor.WHITE){
            startCol = 8;
            startRow = 1;
            step = -1;
            isDown = true;
            letterBorder = WHITE_LETTER_BORDER;
        } else {
            startCol = 1;
            startRow = 8;
            step = 1;
            isDown = false;
            letterBorder = BLACK_LETTER_BORDER;
        }
        builder.append(letterBorder);
        for (int i = startCol; meetsEndCondition(i, isDown); i = i + step){
            builder.append(getBorderNumber(i));
            for (int j = startRow; meetsEndCondition(j, !isDown); j = j + step*-1){
                ChessPosition currPos = new ChessPosition(i, j);
                if (highlightedSquares != null && highlightedSquares.contains(currPos)){
                    if (Objects.equals(currPos, highlightedSquares.getLast())){
                        builder.append(EscapeSequences.SET_BG_COLOR_YELLOW + EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY);
                    } else {
                        builder.append(getHighlightedSquare(currSquareFormat));
                    }
                } else {
                    builder.append(currSquareFormat);
                }
                builder.append(mapPiece(board.getPiece(currPos)));
                currSquareFormat = flipSquareFormatting(currSquareFormat);
            }
            builder.append(getBorderNumber(i));
            builder.append(EscapeSequences.RESET_BG_COLOR + "\n");
            currSquareFormat = flipSquareFormatting(currSquareFormat);
        }
        builder.append(letterBorder);
        return builder.toString();
    }

    private boolean meetsEndCondition(int pos, boolean goingDown){
        if (goingDown){
            return pos >= 1;
        } else {
            return pos <= 8;
        }
    }

    private String getBorderNumber(int num){
        return EscapeSequences.SET_TEXT_COLOR_BLACK + EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " %d ".formatted(num);
    }

    private String flipSquareFormatting(String toFlip){
        if (Objects.equals(toFlip, EscapeSequences.SET_BG_COLOR_WHITE + EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY)){
            return EscapeSequences.SET_BG_COLOR_BLACK + EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY;
        } else {
            return EscapeSequences.SET_BG_COLOR_WHITE + EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY;
        }
    }

    private String getHighlightedSquare(String unhighlighted){
        if (Objects.equals(unhighlighted, EscapeSequences.SET_BG_COLOR_WHITE + EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY)){
            return EscapeSequences.SET_BG_COLOR_LIGHT_GREEN + EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY;
        } else {
            return EscapeSequences.SET_BG_COLOR_DARK_GREEN + EscapeSequences.SET_TEXT_COLOR_LIGHT_GREY;
        }
    }

    private String mapPiece(ChessPiece piece){
        if (piece == null){
            return EscapeSequences.EMPTY;
        }
        return switch (piece.getTeamColor()){
            case WHITE -> mapPieceToStringWhite(piece);
            case BLACK -> mapPieceToStringBlack(piece);
        };
    }

    private String mapPieceToStringWhite(ChessPiece piece){
        return switch (piece.getPieceType()){
            case KING -> EscapeSequences.WHITE_KING;
            case QUEEN -> EscapeSequences.WHITE_QUEEN;
            case ROOK -> EscapeSequences.WHITE_ROOK;
            case KNIGHT -> EscapeSequences.WHITE_KNIGHT;
            case BISHOP -> EscapeSequences.WHITE_BISHOP;
            case PAWN -> EscapeSequences.WHITE_PAWN;
        };
    }

    private String mapPieceToStringBlack(ChessPiece piece){
        return switch (piece.getPieceType()){
            case KING -> EscapeSequences.BLACK_KING;
            case QUEEN -> EscapeSequences.BLACK_QUEEN;
            case ROOK -> EscapeSequences.BLACK_ROOK;
            case KNIGHT -> EscapeSequences.BLACK_KNIGHT;
            case BISHOP -> EscapeSequences.BLACK_BISHOP;
            case PAWN -> EscapeSequences.BLACK_PAWN;
        };
    }

}
