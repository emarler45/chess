package chess;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
/**
 * Represents a single square position on a chess board
 * <p>
 * Note: You can add to this class, but you may not alter
 * signature of the existing methods.
 */
public class ChessPosition {

    private final int row;
    private final int col;

    public ChessPosition(int row, int col) {
        this.row = row;
        this.col = col;
    }

    public ChessPosition(String userInput){
        if (userInput.length() != 2){
            throw new IllegalArgumentException("Move format is <letter><number>, e.g. a1");
        }
        int row = userInput.charAt(1) - '0';
        String colString = String.valueOf(userInput.charAt(0));
        int col = convertInputToPosition(colString);
    }

    /**
     * @return which row this position is in
     * 1 codes for the bottom row
     */
    public int getRow() {
        return this.row;
    }

    /**
     * @return which column this position is in
     * 1 codes for the left column
     */
    public int getColumn() {
        return this.col;
    }

    private int convertInputToPosition(String input){
        input = input.toLowerCase();
        HashMap<String, Integer> cols = new HashMap<>(Map.of(
                "a", 1, "b", 2, "c", 3,"d", 4,
                "e", 5, "f", 6, "g", 7, "h", 8));
        if (!cols.containsKey(input)){
            throw new IllegalArgumentException("The position %s is invalid!".formatted(input));
        }
        return cols.get(input);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ChessPosition that = (ChessPosition) o;
        return row == that.row && col == that.col;
    }

    @Override
    public int hashCode() {
        return Objects.hash(row, col);
    }

    @Override
    public String toString() {
        return String.format("[%d, %d]", row, col);
    }
}
