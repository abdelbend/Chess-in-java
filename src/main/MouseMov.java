package main;

import pieces.Piece;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class MouseMov extends MouseAdapter {
    Board board;
    public MouseMov(Board board){
        this.board = board;
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        if (board.playbackMode) return;
        int sq = board.getSquareSize();
        int ox = board.getBoardOriginX();
        int oy = board.getBoardOriginY();
        int ex = e.getX() - ox;
        int ey = e.getY() - oy;
        if (ex < 0 || ey < 0) return;
        int col = ex / sq;
        int row = ey / sq;
        if (col < 0 || col >= board.cols || row < 0 || row >= board.rows) return;

        if (board.gameOver) return;

        Piece clicked = board.pieceAt(col, row);

        if (board.pieceInPlay == null) {
            board.selectPiece(clicked);
            return;
        }

        // If clicking same color piece, switch selection
        if (clicked != null && clicked.isWhite == board.pieceInPlay.isWhite) {
            board.selectPiece(clicked);
            return;
        }

        // Attempt a move
        Move move = new Move(board, board.pieceInPlay, col, row);
        if (board.isLegalMove(move)) {
            board.makeMove(move);
        } else {
            // Deselect if invalid target
            board.selectPiece(null);
        }
    }
}
