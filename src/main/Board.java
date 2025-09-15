package main;
import pieces.*;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;

public class Board extends JPanel {
    public int Square_size = 70;
    public int rows = 8;
    public int cols = 8;
    public ArrayList<Piece> board_pieces = new ArrayList<>();
    public Piece pieceInPlay;
    public boolean whiteToMove = true;
    public boolean gameOver = false;
    public int enPassantCol = -1, enPassantRow = -1; // valid for one move
    public boolean vsComputer = false;
    public boolean computerIsWhite = false;
    public boolean drawByAgreement = false;
    public boolean playbackMode = false; // history playback mode
    public boolean suppressAIMoves = false; // suppress AI replies (used in playback)
    public String preferredPromotion = null; // force promotion choice (used in playback)
    public ArrayList<MoveRecord> historyMoves = new ArrayList<>();
    private ArrayList<MoveRecord> playbackMoves = new ArrayList<>();
    private int playbackIndex = 0;

    private final MouseMov mouse = new MouseMov(this);
    private final ArrayList<Integer> legalMovesCache = new ArrayList<>();
    private JLabel statusLabel;

    public Board(){
        pieceInPlay = null;
        setPreferredSize(new Dimension(cols* Square_size,rows * Square_size));
        setDoubleBuffered(true);
        this.addMouseListener(mouse);
        this.addMouseMotionListener(mouse);
        addPieces();
        updateStatusLabel();
    }

    public void setStatusLabel(JLabel label) {
        this.statusLabel = label;
        updateStatusLabel();
    }

    public void updateStatusLabel() {
        if (statusLabel == null) return;
        if (playbackMode) {
            String base = "Playback " + playbackIndex + "/" + (playbackMoves == null ? 0 : playbackMoves.size());
            base += "  |  " + (whiteToMove ? "White" : "Black") + " to move";
            if (isInCheck(whiteToMove)) base += " (Check)";
            statusLabel.setText(base);
            return;
        }
        if (gameOver) {
            if (drawByAgreement) {
                statusLabel.setText("Draw by agreement");
            } else {
                boolean side = whiteToMove; // side to move with no moves
                if (isInCheck(side)) {
                    statusLabel.setText("Checkmate – " + (side ? "Black" : "White") + " wins");
                } else {
                    statusLabel.setText("Stalemate");
                }
            }
        } else {
            String base = (whiteToMove ? "White" : "Black") + " to move";
            if (isInCheck(whiteToMove)) base += " (Check)";
            statusLabel.setText(base);
        }
    }

    public void reset() {
        board_pieces.clear();
        whiteToMove = true;
        gameOver = false;
        pieceInPlay = null;
        enPassantCol = -1; enPassantRow = -1;
        legalMovesCache.clear();
        addPieces();
        drawByAgreement = false;
        if (!playbackMode) {
            historyMoves.clear();
        }
        updateStatusLabel();
        repaint();
        if (!suppressAIMoves && vsComputer && computerIsWhite && !gameOver) {
            if (statusLabel != null) statusLabel.setText("Computer thinking...");
            Move first = AI.getBestMove(this, 3);
            if (first != null) makeMove(first);
        }
    }

    public int getSquareSize() {
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());
        int sq = Math.min(w / cols, h / rows);
        if (sq <= 0) sq = Square_size;
        return sq;
    }

    public int getBoardOriginX() {
        int sq = getSquareSize();
        return (getWidth() - cols * sq) / 2;
    }
    public int getBoardOriginY() {
        int sq = getSquareSize();
        return (getHeight() - rows * sq) / 2;
    }

    public void offerDraw() {
        if (gameOver) return;
        if (vsComputer) {
            int res = JOptionPane.showConfirmDialog(this, "Offer a draw to the computer?", "Offer Draw", JOptionPane.YES_NO_OPTION);
            if (res == JOptionPane.YES_OPTION) {
                JOptionPane.showMessageDialog(this, "Computer accepts the draw.");
                drawByAgreement = true;
                gameOver = true;
                updateStatusLabel();
                repaint();
            }
        } else {
            String who = whiteToMove ? "White" : "Black";
            int res = JOptionPane.showConfirmDialog(this, who + " offers a draw. Accept?", "Offer Draw", JOptionPane.YES_NO_OPTION);
            if (res == JOptionPane.YES_OPTION) {
                drawByAgreement = true;
                gameOver = true;
                updateStatusLabel();
                repaint();
            }
        }
    }

    public Piece pieceAt(int col, int row){
        for (Piece piece: board_pieces) {
            if(piece.col == col && piece.row == row)
                return piece;
        }
        return null;
    }

    public void addPieces() {
        // Black (top)
        board_pieces.add(new Rook(this, 0, 0, false));
        board_pieces.add(new Knight(this, 1, 0, false));
        board_pieces.add(new Bishop(this, 2, 0, false));
        board_pieces.add(new Queen(this, 3, 0, false));
        board_pieces.add(new King(this, 4, 0, false));
        board_pieces.add(new Bishop(this, 5, 0, false));
        board_pieces.add(new Knight(this, 6, 0, false));
        board_pieces.add(new Rook(this, 7, 0, false));
        for (int i = 0; i < 8; i++) board_pieces.add(new Pawn(this, i, 1, false, true));

        // White (bottom)
        board_pieces.add(new Rook(this, 0, 7, true));
        board_pieces.add(new Knight(this, 1, 7, true));
        board_pieces.add(new Bishop(this, 2, 7, true));
        board_pieces.add(new Queen(this, 3, 7, true));
        board_pieces.add(new King(this, 4, 7, true));
        board_pieces.add(new Bishop(this, 5, 7, true));
        board_pieces.add(new Knight(this, 6, 7, true));
        board_pieces.add(new Rook(this, 7, 7, true));
        for (int i = 0; i < 8; i++) board_pieces.add(new Pawn(this, i, 6, true, true));
    }

    public void selectPiece(Piece p) {
        if (p == null || p.isWhite != whiteToMove || gameOver) {
            pieceInPlay = null;
            legalMovesCache.clear();
        } else {
            pieceInPlay = p;
            legalMovesCache.clear();
            legalMovesCache.addAll(getLegalMovesForPiece(p));
        }
        repaint();
        updateStatusLabel();
    }

    public void configureVsComputer(boolean vsComp, boolean computerIsWhite) {
        this.vsComputer = vsComp;
        this.computerIsWhite = computerIsWhite;
    }

    public boolean canCastleKingSide(boolean white) {
        // Pre-conditions: king and rook unmoved, path empty, squares not attacked, and not in check
        King king = getKing(white);
        if (king == null || king.hasMoved) return false;
        int baseRow = white ? 7 : 0;
        Piece rook = pieceAt(7, baseRow);
        if (!(rook instanceof Rook) || rook.isWhite != white || rook.hasMoved) return false;
        // path between king and rook must be empty: f (5) and g (6)
        if (pieceAt(5, baseRow) != null || pieceAt(6, baseRow) != null) return false;
        // squares not attacked and current not in check
        if (isSquareAttacked(4, baseRow, !white)) return false;
        if (isSquareAttacked(5, baseRow, !white)) return false;
        if (isSquareAttacked(6, baseRow, !white)) return false;
        return true;
    }

    public boolean canCastleQueenSide(boolean white) {
        King king = getKing(white);
        if (king == null || king.hasMoved) return false;
        int baseRow = white ? 7 : 0;
        Piece rook = pieceAt(0, baseRow);
        if (!(rook instanceof Rook) || rook.isWhite != white || rook.hasMoved) return false;
        // path empty: b(1), c(2), d(3)
        if (pieceAt(1, baseRow) != null || pieceAt(2, baseRow) != null || pieceAt(3, baseRow) != null) return false;
        // squares 4 (e), 3 (d), 2 (c) not attacked
        if (isSquareAttacked(4, baseRow, !white)) return false;
        if (isSquareAttacked(3, baseRow, !white)) return false;
        if (isSquareAttacked(2, baseRow, !white)) return false;
        return true;
    }

    public boolean isSquareAttacked(int col, int row, boolean byWhite) {
        ArrayList<Piece> snapshot = new ArrayList<>(board_pieces);
        for (Piece p : snapshot) {
            if (p.isWhite != byWhite) continue;
            for (Integer sq : p.getAttackedSquares()) {
                int r = sq / 10, c = sq % 10;
                if (r == row && c == col) return true;
            }
        }
        return false;
    }

    public King getKing(boolean white) {
        for (Piece p : board_pieces) if (p instanceof King && p.isWhite == white) return (King)p;
        return null;
    }

    public boolean isInCheck(boolean white) {
        King k = getKing(white);
        if (k == null) return false; // shouldn't happen
        return isSquareAttacked(k.col, k.row, !white);
    }

    public ArrayList<Integer> getLegalMovesForPiece(Piece p) {
        ArrayList<Integer> legal = new ArrayList<>();
        for (Integer dest : p.checkForValidMoves()) {
            int r = dest / 10, c = dest % 10;
            Move m = new Move(this, p, c, r);
            if (isLegalMove(m)) legal.add(dest);
        }
        return legal;
    }

    public ArrayList<Move> getAllLegalMoves(boolean white) {
        ArrayList<Move> all = new ArrayList<>();
        ArrayList<Piece> snapshot = new ArrayList<>(board_pieces);
        for (Piece p : snapshot) {
            if (p.isWhite != white) continue;
            for (Integer dest : p.checkForValidMoves()) {
                int r = dest / 10, c = dest % 10;
                Move m = new Move(this, p, c, r);
                if (isLegalMove(m)) all.add(m);
            }
        }
        return all;
    }

    public boolean isLegalMove(Move move){
        if (move.moved_piece == null) return false;
        if (gameOver) return false;
        if (playbackMode) return false;
        if (move.moved_piece.isWhite != whiteToMove) return false;
        if (move.moved_piece == move.captured_piece) return false;
        if (move.captured_piece != null && move.moved_piece.sameTeam(move.captured_piece)) return false;
        // destination must be within pseudo-legal set
        boolean pseudo = move.moved_piece.checkForValidMoves().contains(move.newRow*10 + move.newCol);
        if (!pseudo) return false;
        // simulate
        return !leavesKingInCheck(move);
    }

    private static class SimState {
        Piece mover, captured, epCaptured, castlingRook;
        int oldCol, oldRow;
        boolean moverHasMoved, pawnFirstMove;
        int rookOldCol, rookOldRow; boolean rookHasMoved; int rookNewCol, rookNewRow;
        int prevEpCol, prevEpRow;
    }

    private SimState applyMoveTemporary(Move move) {
        SimState s = new SimState();
        s.mover = move.moved_piece;
        s.captured = move.captured_piece;
        s.oldCol = s.mover.col; s.oldRow = s.mover.row;
        s.moverHasMoved = s.mover.hasMoved;
        s.pawnFirstMove = (s.mover instanceof Pawn) && ((Pawn)s.mover).firstMove;
        s.prevEpCol = enPassantCol; s.prevEpRow = enPassantRow;
        s.epCaptured = null; s.castlingRook = null;

        // En passant capture
        boolean isEnPassant = (s.mover instanceof Pawn) && s.captured == null && move.newCol != s.oldCol && (enPassantCol == move.newCol && enPassantRow == move.newRow);
        if (isEnPassant) {
            s.epCaptured = pieceAt(move.newCol, s.oldRow);
            if (s.epCaptured != null) board_pieces.remove(s.epCaptured);
        }
        if (s.captured != null) board_pieces.remove(s.captured);

        // Castling
        boolean isCastling = (s.mover instanceof King) && Math.abs(move.newCol - s.oldCol) == 2;
        if (isCastling) {
            int baseRow = s.mover.isWhite ? 7 : 0;
            if (move.newCol > s.oldCol) {
                s.castlingRook = (Rook) pieceAt(7, baseRow);
                if (s.castlingRook != null) {
                    s.rookOldCol = s.castlingRook.col; s.rookOldRow = s.castlingRook.row; s.rookHasMoved = s.castlingRook.hasMoved;
                    s.castlingRook.col = 5; s.castlingRook.row = baseRow;
                    s.castlingRook.x_cord = 5 * Square_size; s.castlingRook.y_cord = baseRow * Square_size;
                    s.castlingRook.hasMoved = true;
                    s.rookNewCol = 5; s.rookNewRow = baseRow;
                }
            } else {
                s.castlingRook = (Rook) pieceAt(0, baseRow);
                if (s.castlingRook != null) {
                    s.rookOldCol = s.castlingRook.col; s.rookOldRow = s.castlingRook.row; s.rookHasMoved = s.castlingRook.hasMoved;
                    s.castlingRook.col = 3; s.castlingRook.row = baseRow;
                    s.castlingRook.x_cord = 3 * Square_size; s.castlingRook.y_cord = baseRow * Square_size;
                    s.castlingRook.hasMoved = true;
                    s.rookNewCol = 3; s.rookNewRow = baseRow;
                }
            }
        }

        // Move piece
        s.mover.col = move.newCol; s.mover.row = move.newRow;
        s.mover.x_cord = s.mover.col * Square_size; s.mover.y_cord = s.mover.row * Square_size;
        s.mover.hasMoved = true;
        if (s.mover instanceof Pawn) ((Pawn)s.mover).firstMove = false;

        // Update en passant
        enPassantCol = -1; enPassantRow = -1;
        if (s.mover instanceof Pawn && Math.abs(move.newRow - s.oldRow) == 2) {
            enPassantCol = move.newCol;
            enPassantRow = (move.newRow + s.oldRow) / 2;
        }
        return s;
    }

    private void undoMoveTemporary(SimState s) {
        // revert en passant target
        enPassantCol = s.prevEpCol; enPassantRow = s.prevEpRow;

        // revert mover
        s.mover.col = s.oldCol; s.mover.row = s.oldRow;
        s.mover.x_cord = s.oldCol * Square_size; s.mover.y_cord = s.oldRow * Square_size;
        s.mover.hasMoved = s.moverHasMoved;
        if (s.mover instanceof Pawn) ((Pawn)s.mover).firstMove = s.pawnFirstMove;

        // revert rook if castling
        if (s.castlingRook != null) {
            s.castlingRook.col = s.rookOldCol; s.castlingRook.row = s.rookOldRow;
            s.castlingRook.x_cord = s.rookOldCol * Square_size; s.castlingRook.y_cord = s.rookOldRow * Square_size;
            s.castlingRook.hasMoved = s.rookHasMoved;
        }

        // add back captured pieces
        if (s.captured != null) board_pieces.add(s.captured);
        if (s.epCaptured != null) board_pieces.add(s.epCaptured);
    }

    private boolean leavesKingInCheck(Move move) {
        SimState s = applyMoveTemporary(move);
        boolean inCheck = isInCheck(move.moved_piece.isWhite);
        undoMoveTemporary(s);
        return inCheck;
    }

    public void makeMove(Move move){
        if (!isLegalMove(move)) return;
        Piece mover = move.moved_piece;
        Piece captured = move.captured_piece;
        int oldCol = mover.col, oldRow = mover.row;

        // En passant
        boolean isEnPassant = (mover instanceof Pawn) && captured == null && move.newCol != oldCol && (enPassantCol == move.newCol && enPassantRow == move.newRow);
        if (isEnPassant) {
            Piece ep = pieceAt(move.newCol, oldRow);
            if (ep != null) board_pieces.remove(ep);
        }

        if (captured != null) board_pieces.remove(captured);

        // Move piece
        mover.col = move.newCol;
        mover.row = move.newRow;
        mover.x_cord = move.newCol * Square_size;
        mover.y_cord = move.newRow * Square_size;
        mover.hasMoved = true;
        if (mover instanceof Pawn) ((Pawn)mover).firstMove = false;

        // Castling rook move
        boolean isCastling = (mover instanceof King) && Math.abs(move.newCol - oldCol) == 2;
        if (isCastling) {
            int baseRow = mover.isWhite ? 7 : 0;
            if (move.newCol > oldCol) { // king side
                Piece rook = pieceAt(7, baseRow);
                if (rook instanceof Rook) {
                    rook.col = 5; rook.row = baseRow;
                    rook.x_cord = 5 * Square_size; rook.y_cord = baseRow * Square_size;
                    rook.hasMoved = true;
                }
            } else { // queen side
                Piece rook = pieceAt(0, baseRow);
                if (rook instanceof Rook) {
                    rook.col = 3; rook.row = baseRow;
                    rook.x_cord = 3 * Square_size; rook.y_cord = baseRow * Square_size;
                    rook.hasMoved = true;
                }
            }
        }

        // Set en-passant target if pawn moved 2 squares
        enPassantCol = -1; enPassantRow = -1;
        if (mover instanceof Pawn && Math.abs(move.newRow - oldRow) == 2) {
            enPassantCol = move.newCol;
            enPassantRow = (move.newRow + oldRow) / 2;
        }

        // Promotion
        String promotionChoice = null;
        if (mover instanceof Pawn) {
            if ((mover.isWhite && mover.row == 0) || (!mover.isWhite && mover.row == 7)) {
                promotionChoice = promotePawn((Pawn)mover);
            }
        }

        // Record move (skip during playback)
        if (!playbackMode) {
            String castleTag = "";
            if (isCastling) castleTag = move.newCol > oldCol ? "K" : "Q";
            String capturedName = (captured == null) ? null : captured.name;
            MoveRecord rec = new MoveRecord(oldCol, oldRow, move.newCol, move.newRow,
                    mover.name, capturedName, promotionChoice, castleTag, isEnPassant);
            historyMoves.add(rec);
        }

        // Toggle turn
        whiteToMove = !whiteToMove;
        pieceInPlay = null;
        legalMovesCache.clear();

        // Check game over
        if (!hasAnyLegalMove(whiteToMove)) {
            gameOver = true;
            boolean check = isInCheck(whiteToMove);
            if (!check) {
                if (vsComputer && whiteToMove == computerIsWhite) {
                    JOptionPane.showMessageDialog(this, "Computer offers a draw (stalemate).");
                } else {
                    JOptionPane.showMessageDialog(this, "Stalemate. Draw.");
                }
            }
        }
        updateStatusLabel();
        repaint();

        // Computer move if enabled
        if (!suppressAIMoves && !gameOver && vsComputer && whiteToMove == computerIsWhite) {
            if (statusLabel != null) statusLabel.setText("Computer thinking...");
            // Compute on EDT to avoid threading issues with board state
            Move aiMove = AI.getBestMove(this, 3); // depth 3 for reasonable play
            if (aiMove != null) {
                makeMove(aiMove);
            } else {
                // no legal moves -> game over already handled
            }
        }
    }

    private boolean hasAnyLegalMove(boolean white) {
        ArrayList<Piece> snapshot = new ArrayList<>(board_pieces);
        for (Piece p : snapshot) {
            if (p.isWhite != white) continue;
            ArrayList<Integer> legal = getLegalMovesForPiece(p);
            if (!legal.isEmpty()) return true;
        }
        return false;
    }

    private String promotePawn(Pawn pawn) {
        String[] options = new String[]{"Queen","Rook","Bishop","Knight"};
        String choice;
        if (preferredPromotion != null) {
            choice = preferredPromotion;
            preferredPromotion = null;
        } else {
            choice = (String) JOptionPane.showInputDialog(
                    this, "Promote to:", "Promotion", JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
            if (choice == null) choice = "Queen";
        }
        Piece promoted;
        switch (choice) {
            case "Rook": promoted = new Rook(this, pawn.col, pawn.row, pawn.isWhite); break;
            case "Bishop": promoted = new Bishop(this, pawn.col, pawn.row, pawn.isWhite); break;
            case "Knight": promoted = new Knight(this, pawn.col, pawn.row, pawn.isWhite); break;
            default: promoted = new Queen(this, pawn.col, pawn.row, pawn.isWhite);
        }
        promoted.hasMoved = true;
        board_pieces.remove(pawn);
        board_pieces.add(promoted);
        return promoted.name;
    }

    public void paintComponent(Graphics g){
        super.paintComponent(g);
        Graphics2D graph = (Graphics2D) g;
        int sq = getSquareSize();
        int ox = getBoardOriginX();
        int oy = getBoardOriginY();
        // Board
        for (int i =0 ; i< rows;i++){
            for (int j = 0; j< cols; j++){
                if((i+j) % 2 == 0)
                    graph.setColor(new Color(155, 91, 22));
                else
                    graph.setColor(new Color(194, 140, 86));
                graph.fillRect(ox + j * sq , oy + i * sq , sq, sq);
            }
        }
        // Highlights for selected piece (disabled during playback)
        if (!playbackMode && pieceInPlay != null) {
            for (Integer dest : legalMovesCache) {
                int r = dest / 10, c = dest % 10;
                Piece at = pieceAt(c, r);
                if (at == null) graph.setColor(new Color(88, 204, 50,190));
                else graph.setColor(new Color(239, 62, 75,190));
                graph.fillRect(ox + c * sq, oy + r * sq, sq, sq);
            }
        }
        // Pieces
        for (Piece piece: board_pieces) {
            piece.place_piece(graph);
        }
    }

    // ===== History & Playback =====

    public GameRecord exportGameRecord(String title) {
        GameRecord rec = new GameRecord();
        rec.title = title == null ? "" : title;
        rec.mode = vsComputer ? "1vComputer" : "1v1";
        rec.humanIsWhite = vsComputer ? !computerIsWhite : true;
        rec.result = computeResultString();
        rec.moves.addAll(historyMoves);
        return rec;
    }

    public String computeResultString() {
        if (!gameOver) return "";
        if (drawByAgreement) return "Draw by agreement";
        boolean side = whiteToMove; // side with no moves
        if (isInCheck(side)) return (side ? "Black" : "White") + " wins";
        return "Stalemate";
    }

    public void enterPlayback(GameRecord rec) {
        playbackMode = true;
        suppressAIMoves = true;
        vsComputer = false;
        computerIsWhite = false;
        playbackMoves = new ArrayList<>(rec.moves);
        setPlaybackIndex(0);
    }

    public void exitPlayback() {
        playbackMode = false;
        suppressAIMoves = false;
        reset();
    }

    public boolean isPlaybackMode() { return playbackMode; }
    public int getPlaybackIndex() { return playbackIndex; }
    public int getPlaybackLength() { return playbackMoves == null ? 0 : playbackMoves.size(); }

    public void setPlaybackIndex(int idx) {
        if (playbackMoves == null) return;
        if (idx < 0) idx = 0;
        if (idx > playbackMoves.size()) idx = playbackMoves.size();
        // Rebuild from start
        boolean prevPlayback = playbackMode;
        boolean prevSuppress = suppressAIMoves;
        playbackMode = true;
        suppressAIMoves = true;

        board_pieces.clear();
        whiteToMove = true;
        gameOver = false;
        pieceInPlay = null;
        enPassantCol = -1; enPassantRow = -1;
        legalMovesCache.clear();
        drawByAgreement = false;
        addPieces();

        for (int i = 0; i < idx; i++) {
            MoveRecord mr = playbackMoves.get(i);
            Piece p = pieceAt(mr.fromCol, mr.fromRow);
            if (p == null) break; // malformed history
            preferredPromotion = mr.promotion; // apply promotion choice if any
            Move m = new Move(this, p, mr.toCol, mr.toRow);
            // Apply using internal variant to avoid AI and recording
            superMakeMoveForPlayback(m);
        }
        playbackIndex = idx;
        playbackMode = prevPlayback;
        suppressAIMoves = prevSuppress;
        // Stay in playback mode after rebuild
        playbackMode = true;
        suppressAIMoves = true;
        updateStatusLabel();
        repaint();
    }

    public void playbackStart() { setPlaybackIndex(0); }
    public void playbackPrev() { setPlaybackIndex(playbackIndex - 1); }
    public void playbackNext() { setPlaybackIndex(playbackIndex + 1); }
    public void playbackEnd() { setPlaybackIndex(getPlaybackLength()); }

    // Internal move apply for playback (no legality check, no recording, no AI)
    private void superMakeMoveForPlayback(Move move) {
        Piece mover = move.moved_piece;
        Piece captured = move.captured_piece;
        int oldCol = mover.col, oldRow = mover.row;

        // En passant
        boolean isEnPassant = (mover instanceof Pawn) && captured == null && move.newCol != oldCol && (enPassantCol == move.newCol && enPassantRow == move.newRow);
        if (isEnPassant) {
            Piece ep = pieceAt(move.newCol, oldRow);
            if (ep != null) board_pieces.remove(ep);
        }
        if (captured != null) board_pieces.remove(captured);

        mover.col = move.newCol;
        mover.row = move.newRow;
        mover.x_cord = move.newCol * Square_size;
        mover.y_cord = move.newRow * Square_size;
        mover.hasMoved = true;
        if (mover instanceof Pawn) ((Pawn)mover).firstMove = false;

        // Castling
        if (mover instanceof King && Math.abs(move.newCol - oldCol) == 2) {
            int baseRow = mover.isWhite ? 7 : 0;
            if (move.newCol > oldCol) {
                Piece rook = pieceAt(7, baseRow);
                if (rook instanceof Rook) {
                    rook.col = 5; rook.row = baseRow;
                    rook.x_cord = 5 * Square_size; rook.y_cord = baseRow * Square_size;
                    rook.hasMoved = true;
                }
            } else {
                Piece rook = pieceAt(0, baseRow);
                if (rook instanceof Rook) {
                    rook.col = 3; rook.row = baseRow;
                    rook.x_cord = 3 * Square_size; rook.y_cord = baseRow * Square_size;
                    rook.hasMoved = true;
                }
            }
        }

        // En passant target
        enPassantCol = -1; enPassantRow = -1;
        if (mover instanceof Pawn && Math.abs(move.newRow - oldRow) == 2) {
            enPassantCol = move.newCol;
            enPassantRow = (move.newRow + oldRow) / 2;
        }

        // Promotion
        if (mover instanceof Pawn) {
            if ((mover.isWhite && mover.row == 0) || (!mover.isWhite && mover.row == 7)) {
                promotePawn((Pawn)mover);
            }
        }

        whiteToMove = !whiteToMove;
        pieceInPlay = null;
        legalMovesCache.clear();
    }
}
