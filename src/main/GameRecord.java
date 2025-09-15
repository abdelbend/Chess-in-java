package main;

import java.util.ArrayList;
import java.util.List;

public class GameRecord {
    public String id;              
    public String title;           
    public long createdAt;        
    public String mode;            // "1v1" or "1vComputer"
    public boolean humanIsWhite;   // only relevant for vs computer
    public String result;          //"White wins", "Black wins", "Stalemate", "Draw by agreement", or ""
    public List<MoveRecord> moves = new ArrayList<>();

    public GameRecord() {}
}

