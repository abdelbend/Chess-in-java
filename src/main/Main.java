package main;

import javax.swing.*;
import java.awt.*;

public class Main {
    public static void main(String[] args){
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Chess");
            frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

            Board board = new Board();

            // Status bar
            JLabel status = new JLabel(" ");
            status.setBorder(BorderFactory.createEmptyBorder(4,8,4,8));
            board.setStatusLabel(status);

            // Playback controls (initially hidden)
            JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JButton btnStart = new JButton("⏮");
            JButton btnPrev = new JButton("◀");
            JButton btnNext = new JButton("▶");
            JButton btnEnd = new JButton("⏭");
            controls.add(new JLabel("History:"));
            controls.add(btnStart);
            controls.add(btnPrev);
            controls.add(btnNext);
            controls.add(btnEnd);
            controls.setVisible(false);

            // Layout
            JPanel root = new JPanel(new BorderLayout());
            root.add(controls, BorderLayout.NORTH);
            root.add(board, BorderLayout.CENTER);
            root.add(status, BorderLayout.SOUTH);

            // Menu
            JMenuBar menuBar = new JMenuBar();
            JMenu gameMenu = new JMenu("Game");
            JMenuItem newGame = new JMenuItem("New Game");
            newGame.addActionListener(e -> {
                if (board.isPlaybackMode()) {
                    board.exitPlayback();
                } else {
                    board.reset();
                }
            });
            gameMenu.add(newGame);
            JMenuItem offerDraw = new JMenuItem("Offer Draw");
            offerDraw.addActionListener(e -> board.offerDraw());
            gameMenu.add(offerDraw);
            menuBar.add(gameMenu);

            JMenu historyMenu = new JMenu("History");
            JMenuItem saveGame = new JMenuItem("Save Current Game...");
            saveGame.addActionListener(e -> {
                if (board.isPlaybackMode()) {
                    JOptionPane.showMessageDialog(frame, "Exit playback to save a game.", "History", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                String title = JOptionPane.showInputDialog(frame, "Title for this game:", "Save Game", JOptionPane.QUESTION_MESSAGE);
                if (title == null) title = "";
                GameRecord rec = board.exportGameRecord(title);
                try {
                    java.io.File saved = HistoryManager.saveGame(rec);
                    JOptionPane.showMessageDialog(frame, "Saved to: " + saved.getPath(), "History", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(frame, "Failed to save: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            });
            historyMenu.add(saveGame);

            JMenuItem loadGame = new JMenuItem("Load Game from History...");
            loadGame.addActionListener(e -> {
                javax.swing.JFileChooser fc = new javax.swing.JFileChooser(HistoryManager.getHistoryDir());
                fc.setDialogTitle("Choose a saved game (JSON)");
                fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("JSON Files", "json"));
                int res = fc.showOpenDialog(frame);
                if (res == javax.swing.JFileChooser.APPROVE_OPTION) {
                    java.io.File f = fc.getSelectedFile();
                    try {
                        GameRecord rec = HistoryManager.loadGame(f);
                        board.enterPlayback(rec);
                        controls.setVisible(true);
                        frame.revalidate();
                        frame.repaint();
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(frame, "Failed to load: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            });
            historyMenu.add(loadGame);

            JMenuItem exitPlayback = new JMenuItem("Exit Playback");
            exitPlayback.addActionListener(e -> {
                if (board.isPlaybackMode()) {
                    board.exitPlayback();
                    controls.setVisible(false);
                }
            });
            historyMenu.add(exitPlayback);

            menuBar.add(historyMenu);
            frame.setJMenuBar(menuBar);

            frame.setContentPane(root);

            // Ask for game mode
            String[] modes = new String[]{"1v1","1vComputer"};
            String mode = (String) JOptionPane.showInputDialog(frame, "Select mode:", "Start", JOptionPane.PLAIN_MESSAGE, null, modes, modes[0]);
            if (mode == null) mode = modes[0];
            if (mode.equals("1vComputer")) {
                String[] sides = new String[]{"Play as White","Play as Black"};
                String side = (String) JOptionPane.showInputDialog(frame, "Choose your side:", "Start", JOptionPane.PLAIN_MESSAGE, null, sides, sides[0]);
                boolean humanIsWhite = side == null || side.equals(sides[0]);
                board.configureVsComputer(true, !humanIsWhite);
                // If computer is white, let it move first
                if (board.computerIsWhite) {
                    if (!board.getAllLegalMoves(true).isEmpty()) {
                        if (status != null) status.setText("Computer thinking...");
                        Move first = AI.getBestMove(board, 3);
                        if (first != null) board.makeMove(first);
                    }
                }
            } else {
                board.configureVsComputer(false, false);
            }

            // Bind keyboard arrows for playback
            javax.swing.InputMap im = root.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
            javax.swing.ActionMap am = root.getActionMap();
            im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_LEFT, 0), "histPrev");
            im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_RIGHT, 0), "histNext");
            im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_HOME, 0), "histStart");
            im.put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_END, 0), "histEnd");
            am.put("histPrev", new javax.swing.AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e1) { if (board.isPlaybackMode()) board.playbackPrev(); }
            });
            am.put("histNext", new javax.swing.AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e12) { if (board.isPlaybackMode()) board.playbackNext(); }
            });
            am.put("histStart", new javax.swing.AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e13) { if (board.isPlaybackMode()) board.playbackStart(); }
            });
            am.put("histEnd", new javax.swing.AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e14) { if (board.isPlaybackMode()) board.playbackEnd(); }
            });

            // Wire playback buttons
            btnStart.addActionListener(e -> board.playbackStart());
            btnPrev.addActionListener(e -> board.playbackPrev());
            btnNext.addActionListener(e -> board.playbackNext());
            btnEnd.addActionListener(e -> board.playbackEnd());

            frame.setSize(new Dimension(800, 870));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
