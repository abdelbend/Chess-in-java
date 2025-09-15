package main;

import pieces.*;

import java.util.ArrayList;

public class TestRunner {
    private static int passed = 0;
    private static int failed = 0;

    private static void assertTrue(String name, boolean cond) {
        if (cond) {
            System.out.println("PASS: " + name);
            passed++;
        } else {
            System.out.println("FAIL: " + name);
            failed++;
        }
    }

    private static Piece get(Board b, int c, int r) { return b.pieceAt(c, r); }

    private static void testInitialSetup() {
        Board b = new Board();
        assertTrue("Initial piece count", b.board_pieces.size() == 32);
        Piece wk = b.pieceAt(4,7), bk = b.pieceAt(4,0);
        assertTrue("White king at e1", wk instanceof King && wk.isWhite);
        assertTrue("Black king at e8", bk instanceof King && !bk.isWhite);
        assertTrue("White rook at a1", b.pieceAt(0,7) instanceof Rook && b.pieceAt(0,7).isWhite);
        assertTrue("White rook at h1", b.pieceAt(7,7) instanceof Rook && b.pieceAt(7,7).isWhite);
        assertTrue("Black rook at a8", b.pieceAt(0,0) instanceof Rook && !b.pieceAt(0,0).isWhite);
        assertTrue("Black rook at h8", b.pieceAt(7,0) instanceof Rook && !b.pieceAt(7,0).isWhite);
    }

    private static void testInitialLegalMoves() {
        Board b = new Board();
        ArrayList<Move> moves = b.getAllLegalMoves(true);
        assertTrue("Initial white legal moves == 20", moves.size() == 20);
    }

    private static void testIllegalSelectBlackOnWhiteTurn() {
        Board b = new Board();
        Piece blackPawn = b.pieceAt(0,1);
        Move m = new Move(b, blackPawn, 0, 2);
        assertTrue("Cannot move black on white turn", !b.isLegalMove(m));
    }

    private static void testCastlingKingSideWhite() {
        Board b = new Board();
        // Clear f1 (5,7) and g1 (6,7)
        Piece f1 = b.pieceAt(5,7);
        Piece g1 = b.pieceAt(6,7);
        if (f1 != null) b.board_pieces.remove(f1);
        if (g1 != null) b.board_pieces.remove(g1);

        assertTrue("White can castle king side pre-check", b.canCastleKingSide(true));
        Piece king = b.pieceAt(4,7);
        Move castle = new Move(b, king, 6, 7);
        assertTrue("Castle move is legal", b.isLegalMove(castle));
        b.makeMove(castle);
        assertTrue("King on g1", b.pieceAt(6,7) instanceof King && b.pieceAt(6,7).isWhite);
        Piece rook = b.pieceAt(5,7);
        assertTrue("Rook moved to f1", rook instanceof Rook && rook.isWhite);
    }

    private static void testEnPassantWhiteCapturesBlack() {
        Board b = new Board();
        // Sequence: e2->e4, a7->a6, e4->e5, d7->d5, e5xd6 ep
        // e2->e4
        Piece wp = b.pieceAt(4,6);
        Move m1 = new Move(b, wp, 4, 4);
        assertTrue("e2->e4 legal", b.isLegalMove(m1));
        b.makeMove(m1);
        // a7->a6
        Piece bpA = b.pieceAt(0,1);
        Move m2 = new Move(b, bpA, 0, 2);
        assertTrue("a7->a6 legal", b.isLegalMove(m2));
        b.makeMove(m2);
        // e4->e5
        Piece wp2 = b.pieceAt(4,4);
        Move m3 = new Move(b, wp2, 4, 3);
        assertTrue("e4->e5 legal", b.isLegalMove(m3));
        b.makeMove(m3);
        // d7->d5 (double)
        Piece bpD = b.pieceAt(3,1);
        Move m4 = new Move(b, bpD, 3, 3);
        assertTrue("d7->d5 legal double", b.isLegalMove(m4));
        b.makeMove(m4);
        // en passant: e5xd6 (4,3)->(3,2)
        Piece wp3 = b.pieceAt(4,3);
        Move m5 = new Move(b, wp3, 3, 2);
        assertTrue("en passant legal", b.isLegalMove(m5));
        b.makeMove(m5);
        assertTrue("White pawn now on d6", b.pieceAt(3,2) instanceof Pawn && b.pieceAt(3,2).isWhite);
        assertTrue("Black pawn from d5 removed", b.pieceAt(3,3) == null);
    }

    public static void main(String[] args) {
        testInitialSetup();
        testInitialLegalMoves();
        testIllegalSelectBlackOnWhiteTurn();
        testCastlingKingSideWhite();
        testEnPassantWhiteCapturesBlack();

        System.out.println("--- Summary ---");
        System.out.println("Passed: " + passed + ", Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }
}

