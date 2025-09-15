package pieces;
import main.Board;

import java.awt.image.BufferedImage;
import java.util.ArrayList;


public class King extends Piece{
    public King(Board board,int col,int row,boolean isWhite){
        super(board);
        this.col = col;
        this.row = row;
        this.isWhite = isWhite;
        this.x_cord = col * board.Square_size;
        this.y_cord = row * board.Square_size;
        this.name = "King";
        this.piece_pic = pieces_pic.getSubimage(0 * image_size , isWhite ? 0 : image_size ,image_size,image_size).getScaledInstance(board.Square_size,board.Square_size, BufferedImage.SCALE_SMOOTH);
    }

    @Override
    public ArrayList<Integer> checkForValidMoves(){
        ArrayList<Integer> moves = new ArrayList<>();
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                int rr = row + dr;
                int cc = col + dc;
                if (inBounds(cc, rr)) {
                    Piece at = board.pieceAt(cc, rr);
                    if (at == null || !this.sameTeam(at)) {
                        moves.add(rr * 10 + cc);
                    }
                }
            }
        }
        // Castling options (validated in board)
        if (board.canCastleKingSide(this.isWhite)) {
            moves.add(row * 10 + (col + 2));
        }
        if (board.canCastleQueenSide(this.isWhite)) {
            moves.add(row * 10 + (col - 2));
        }
        return moves;
    }

    @Override
    public ArrayList<Integer> getAttackedSquares() {
        ArrayList<Integer> moves = new ArrayList<>();
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                int rr = row + dr;
                int cc = col + dc;
                if (inBounds(cc, rr)) {
                    moves.add(rr * 10 + cc);
                }
            }
        }
        return moves;
    }
}

