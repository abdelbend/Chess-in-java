package main;

import pieces.*;

import java.util.ArrayList;
import java.util.Comparator;

public class AI {

    public static Move getBestMove(Board board, int depth) {
        boolean side = board.whiteToMove;
        ArrayList<Move> moves = board.getAllLegalMoves(side);
        if (moves.isEmpty()) return null;
        Move best = null;
        int bestScore = side ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        for (Move m : moves) {
            Object s = invokeApply(board, m);
            int score = minimax(board, depth - 1, !side, Integer.MIN_VALUE, Integer.MAX_VALUE);
            invokeUndo(board, s);
            if (side) {
                if (score > bestScore) { bestScore = score; best = m; }
            } else {
                if (score < bestScore) { bestScore = score; best = m; }
            }
        }
        return best;
    }

    private static int minimax(Board board, int depth, boolean side, int alpha, int beta) {
        if (depth == 0 || board.gameOver) {
            return evaluate(board);
        }
        ArrayList<Move> moves = board.getAllLegalMoves(side);
        if (moves.isEmpty()) {
            return evaluate(board); // checkmate/stalemate reflected in evaluation
        }
        // Simple ordering: captures first
        moves.sort(Comparator.comparingInt((Move m) -> m.captured_piece != null ? 1 : 0).reversed());

        if (side) {
            int best = Integer.MIN_VALUE;
            for (Move m : moves) {
                Object s = invokeApply(board, m);
                int val = minimax(board, depth - 1, !side, alpha, beta);
                invokeUndo(board, s);
                best = Math.max(best, val);
                alpha = Math.max(alpha, val);
                if (beta <= alpha) break;
            }
            return best;
        } else {
            int best = Integer.MAX_VALUE;
            for (Move m : moves) {
                Object s = invokeApply(board, m);
                int val = minimax(board, depth - 1, !side, alpha, beta);
                invokeUndo(board, s);
                best = Math.min(best, val);
                beta = Math.min(beta, val);
                if (beta <= alpha) break;
            }
            return best;
        }
    }

    private static int pieceValue(Piece p) {
        if (p instanceof Pawn) return 100;
        if (p instanceof Knight) return 320;
        if (p instanceof Bishop) return 330;
        if (p instanceof Rook) return 500;
        if (p instanceof Queen) return 900;
        if (p instanceof King) return 20000;
        return 0;
    }

    private static int evaluate(Board board) {
        int score = 0;
        for (Piece p : board.board_pieces) {
            int val = pieceValue(p);
            score += p.isWhite ? val : -val;
        }
        // Minor bonus for mobility
        int mobility = board.getAllLegalMoves(true).size() - board.getAllLegalMoves(false).size();
        score += mobility;
        // Check bonus/penalty
        if (board.isInCheck(true)) score -= 50;
        if (board.isInCheck(false)) score += 50;

        // Game over tweaks
        if (board.gameOver) {
            boolean side = board.whiteToMove;
            if (board.isInCheck(side)) {
                // checkmate against side to move
                score += side ? -100000 : 100000;
            }
        }
        return score;
    }

    private static Object invokeApply(Board board, Move m) {
        try {
            java.lang.reflect.Method method = Board.class.getDeclaredMethod("applyMoveTemporary", Move.class);
            method.setAccessible(true);
            return method.invoke(board, m);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void invokeUndo(Board board, Object s) {
        try {
            for (java.lang.reflect.Method method : Board.class.getDeclaredMethods()) {
                if (method.getName().equals("undoMoveTemporary") && method.getParameterCount() == 1) {
                    method.setAccessible(true);
                    method.invoke(board, s);
                    return;
                }
            }
            throw new RuntimeException("undoMoveTemporary method not found");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}

