package pieces;
import main.Board;

import java.awt.image.BufferedImage;
import java.util.ArrayList;


public class Pawn extends Piece{
    public boolean firstMove;
    public Pawn(Board board, int col, int row, boolean isWhite, boolean firstMove){
        super(board);
        this.col = col;
        this.row = row;
        this.isWhite = isWhite;
        this.x_cord = col * board.Square_size;
        this.y_cord = row * board.Square_size;
        this.name = "Pawn";
        this.firstMove = firstMove;
        this.piece_pic = pieces_pic.getSubimage(5 * image_size , isWhite ? 0 : image_size ,image_size,image_size).getScaledInstance(board.Square_size,board.Square_size, BufferedImage.SCALE_SMOOTH);
    }
    @Override
    public ArrayList<Integer> checkForValidMoves(){
        ArrayList<Integer> moves = new ArrayList<>();
        int dir = isWhite ? -1 : 1;

        // single step forward if empty
        int oneRow = row + dir;
        if (oneRow >= 0 && oneRow < board.rows && board.pieceAt(col, oneRow) == null) {
            moves.add(oneRow * 10 + col);
            // double step on first move if path is clear
            int twoRow = row + 2 * dir;
            if (firstMove && twoRow >= 0 && twoRow < board.rows && board.pieceAt(col, twoRow) == null) {
                moves.add(twoRow * 10 + col);
            }
        }

        // captures and en passant
        int[] dcs = new int[]{-1, 1};
        for (int dc : dcs) {
            int cc = col + dc;
            int rr = row + dir;
            if (cc >= 0 && cc < board.cols && rr >= 0 && rr < board.rows) {
                Piece target = board.pieceAt(cc, rr);
                if (target != null && target.isWhite != this.isWhite) {
                    moves.add(rr * 10 + cc);
                } else {
                    // en passant capture square
                    if (board.enPassantCol == cc && board.enPassantRow == rr) {
                        moves.add(rr * 10 + cc);
                    }
                }
            }
        }
        return moves;
    }

    @Override
    public ArrayList<Integer> getAttackedSquares() {
        ArrayList<Integer> atk = new ArrayList<>();
        int dir = isWhite ? -1 : 1;
        int rr = row + dir;
        if (rr >= 0 && rr < board.rows) {
            if (col - 1 >= 0) atk.add(rr * 10 + (col - 1));
            if (col + 1 < board.cols) atk.add(rr * 10 + (col + 1));
        }
        return atk;
    }
}

