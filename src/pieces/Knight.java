package pieces;
import main.Board;

import java.awt.image.BufferedImage;
import java.util.ArrayList;


public class Knight extends Piece{
    public Knight(Board board,int col,int row,boolean isWhite){
        super(board);
        this.col = col;
        this.row = row;
        this.isWhite = isWhite;
        this.x_cord = col * board.Square_size;
        this.y_cord = row * board.Square_size;
        this.name = "Knight";
        this.piece_pic = pieces_pic.getSubimage(3 * image_size , isWhite ? 0 : image_size ,image_size,image_size).getScaledInstance(board.Square_size,board.Square_size, BufferedImage.SCALE_SMOOTH);
    }
    @Override
    public ArrayList<Integer> checkForValidMoves(){
        ArrayList<Integer> moves = new ArrayList<>();
        int[][] deltas = new int[][]{
                {1,2},{2,1},{-1,2},{-2,1},{1,-2},{2,-1},{-1,-2},{-2,-1}
        };
        for (int[] d: deltas) {
            int cc = col + d[0];
            int rr = row + d[1];
            if (inBounds(cc, rr)) {
                Piece at = board.pieceAt(cc, rr);
                if (at == null || !this.sameTeam(at)) {
                    moves.add(rr * 10 + cc);
                }
            }
        }
        return moves;
    }

}
