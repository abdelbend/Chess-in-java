package main;

public class MoveRecord {
    public int fromCol;
    public int fromRow;
    public int toCol;
    public int toRow;
    public String piece;          
    public String capture;        // captured piece name or null
    public String promotion;      // promotion piece name or null
    public String castle;         // "K" | "Q" | "" for none
    public boolean enPassant;

    public MoveRecord() {}

    public MoveRecord(int fromCol, int fromRow, int toCol, int toRow,
                      String piece, String capture, String promotion,
                      String castle, boolean enPassant) {
        this.fromCol = fromCol;
        this.fromRow = fromRow;
        this.toCol = toCol;
        this.toRow = toRow;
        this.piece = piece;
        this.capture = capture;
        this.promotion = promotion;
        this.castle = castle == null ? "" : castle;
        this.enPassant = enPassant;
    }
}

