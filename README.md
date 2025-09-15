# Chess (Java Swing)

A simple, full‑rules chess application written in Java/Swing with legal move generation, check/checkmate detection, and a basic minimax AI with alpha‑beta pruning. Supports human vs. human and human vs. computer modes, with visual move hints and menu actions.

## Features

- Play modes: `1v1` or `1vComputer` (choose side)
- Full move legality: king safety, pins, and turn enforcement
- Special rules: castling (both sides), en passant, promotion (choose piece)
- Check, checkmate, stalemate detection; draw by agreement
- Basic AI: depth‑limited minimax with alpha‑beta pruning and simple ordering
- Visual highlights (green = quiet moves, red = captures)
 - History: save games as JSON, load and review with playback controls (buttons and arrow keys)

## Project Structure

```
Chess-master/
├─ src/
│  ├─ main/
│  │  ├─ Main.java         # App entry (Swing UI, menu, mode selection)
│  │  ├─ Board.java        # Game state, rules, rendering, move legality
│  │  ├─ Move.java         # Move model (from/to, captured)
│  │  ├─ MouseMov.java     # Mouse input (select and move)
│  │  └─ AI.java           # Minimax + alpha‑beta using Board simulation
│  ├─ pieces/
│  │  ├─ Piece.java        # Base class (sprites, helpers)
│  │  ├─ King.java, Queen.java, Rook.java, Bishop.java, Knight.java, Pawn.java
│  └─ res_pieces/
│     └─ pieces.png        # Sprite sheet (12 sprites: white/black × 6)
│
├─ src/out/                # Precompiled classes (optional to use)
│  ├─ main/*.class
│  └─ pieces/*.class
└─ .idea/, .gitignore, untitled.iml
```

## How to Run

You need a Java 8+ JRE/JDK.

- Using precompiled classes (fastest):
  - Windows: `java -cp "src/out;src" main.Main`
  - macOS/Linux: `java -cp "src/out:src" main.Main`

  Including `src` on the classpath allows the app to load `src/res_pieces/pieces.png` as a classpath resource.

- Compile from sources:
  - Create the output directory if needed: `mkdir src/out` (or via your IDE)
  - Compile all sources:
    - Windows PowerShell: `javac -cp src -d src/out src/main/*.java src/pieces/*.java`
    - macOS/Linux (bash): `javac -cp src -d src/out src/main/*.java src/pieces/*.java`
  - Run:
    - Windows: `java -cp "src/out;src" main.Main`
    - macOS/Linux: `java -cp "src/out:src" main.Main`

## How to Play

- On startup, choose `1v1` or `1vComputer` and, if vs. computer, your side.
- Click a piece to select it; legal destinations highlight:
  - Green = quiet moves, Red = captures
- Click a highlighted square to move. The status bar shows whose turn it is and if a side is in check.
- Menu `Game → New Game` resets the board. `Game → Offer Draw` proposes a draw (mutual in 1v1, auto-accept in vs. computer).
- Promotion prompts to choose the new piece.

## History & Playback

- Save: Menu `History → Save Current Game…` to write a JSON file under `history/`.
- Load: Menu `History → Load Game from History…` and pick a `.json` file.
- Playback controls: toolbar at the top becomes visible after loading a game.
  - Buttons: ⏮ start, ◀ previous, ▶ next, ⏭ end
  - Keyboard: Left/Right to step one move; Home/End to jump
- Exit playback: `History → Exit Playback` or `Game → New Game`.

Files are placed in `history/` and named like `YYYYMMDD-HHMMSS-title-<uuid>.json`.

### JSON Schema (per game)

```
{
  "id": "<uuid>",
  "title": "optional",
  "createdAt": 1699999999999,
  "mode": "1v1" | "1vComputer",
  "humanIsWhite": true,
  "result": "White wins" | "Black wins" | "Stalemate" | "Draw by agreement" | "",
  "moves": [
    {
      "from": [c, r],
      "to": [c, r],
      "piece": "Pawn|Knight|Bishop|Rook|Queen|King",
      "capture": null | "...",
      "promotion": null | "Queen|Rook|Bishop|Knight",
      "castle": "" | "K" | "Q",
      "enPassant": true|false
    }
  ]
}
```

Programmatic helpers: `HistoryManager.saveGame(GameRecord)`, `HistoryManager.loadGame(File)`, `Board.exportGameRecord(title)`, `Board.enterPlayback(record)`, `Board.exitPlayback()`, and `Board.playbackStart/Prev/Next/End()`.

## Rules and Logic

- Move generation is two‑phase:
  1) Pseudo‑legal moves per piece (e.g., sliders scan lines, knights jump). Pawns include pushes, captures, double push if first move, and en passant candidates.
  2) Legality filter via simulation that rejects moves leaving own king in check.
- King safety: `Board.isSquareAttacked(...)` uses each piece’s attacked squares. Castling checks all required preconditions: unmoved rook/king, clear path, not in check, transit squares not attacked.
- En passant: tracked using `enPassantCol/enPassantRow`, valid for exactly one opposing reply.
- Promotion: prompts for `Queen/Rook/Bishop/Knight`.
- Game over: checkmate (no legal moves and in check) or stalemate (no legal moves and not in check). Draw by agreement is supported.

## AI Overview

- `AI.getBestMove(board, depth)`
  - Depth‑limited minimax with alpha‑beta pruning.
  - Simple move ordering prioritizes captures.
  - Static evaluation: material score (King=20000, Queen=900, Rook=500, Bishop=330, Knight=320, Pawn=100), plus small mobility term and check bonus/penalty.
- Simulation
  - Uses `Board.applyMoveTemporary` and `undoMoveTemporary` via reflection to evaluate positions without mutating the visible state.

## Key Classes

- `main.Main` — Swing bootstrap; frame, menu, mode selection, initial AI move if computer is white.
- `main.Board` — Core model and view:
  - Board state, turn, legal move generation, check detection, game termination, promotion, castling, en passant, draw offer.
  - Rendering: board squares, highlights, and piece sprites.
  - Computer integration: after each human move, requests an AI reply when enabled.
- `main.Move` — Immutable move information used by legality checks and AI.
- `main.MouseMov` — Mouse handler for selecting and moving pieces.
- `pieces.*` — Piece subclasses implement pseudo‑legal moves and attacked squares; `Piece` handles sprite loading and drawing.


