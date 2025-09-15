package pieces;

import main.Board;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;

public class Piece {
    public Board board;
    public int col, row, x_cord, y_cord;
    public boolean isWhite;
    public String name;
    public BufferedImage pieces_pic;
    protected int image_size;
    public Image piece_pic;
    public boolean hasMoved = false;

    public Piece(Board board) {
        this.board = board;
        try {
            InputStream is = Piece.class.getResourceAsStream("/pieces.png");
            if (is == null) {
                is = Piece.class.getResourceAsStream("/res_pieces/pieces.png");
            }
            if (is != null) {
                pieces_pic = ImageIO.read(is);
            } else {
                // Fallback to relative file path when running from sources
                File file = new File("res_pieces/pieces.png");
                pieces_pic = ImageIO.read(file);
            }
            image_size = pieces_pic.getWidth() / 6;
        } catch (IOException e) {
            throw new RuntimeException("Failed to load piece sprites", e);
        }
    }

    public boolean sameTeam(Piece p2) {
        if (p2 == null) return false;
        return this.isWhite == p2.isWhite;
    }

    protected boolean inBounds(int c, int r) {
        return c >= 0 && c < board.cols && r >= 0 && r < board.rows;
    }

    protected void scanDirection(ArrayList<Integer> moves, int dc, int dr) {
        int c = this.col + dc;
        int r = this.row + dr;
        while (inBounds(c, r)) {
            Piece at = board.pieceAt(c, r);
            if (at == null) {
                moves.add(r * 10 + c);
            } else {
                if (!this.sameTeam(at)) {
                    moves.add(r * 10 + c);
                }
                break;
            }
            c += dc;
            r += dr;
        }
    }

    public ArrayList<Integer> checkForValidMoves() {
        return new ArrayList<>();
    }

    public ArrayList<Integer> getAttackedSquares() {
        // By default, same as pseudo-legal moves for sliders/knight.
        return checkForValidMoves();
    }

    public void place_piece(Graphics2D graph){
        int sq = board.getSquareSize();
        int ox = board.getBoardOriginX();
        int oy = board.getBoardOriginY();
        int px = ox + col * sq;
        int py = oy + row * sq;
        graph.drawImage(piece_pic, px, py, sq, sq, null);
    }
}
