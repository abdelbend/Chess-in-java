package main;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HistoryManager {
    private static final File HISTORY_DIR = new File("history");

    public static File getHistoryDir() {
        return HISTORY_DIR;
    }

    private static void ensureDir() {
        if (!HISTORY_DIR.exists()) {
            //noinspection ResultOfMethodCallIgnored
            HISTORY_DIR.mkdirs();
        }
    }

    public static String generateId() {
        return UUID.randomUUID().toString();
    }

    public static File saveGame(GameRecord record) throws IOException {
        ensureDir();
        if (record.id == null || record.id.isEmpty()) record.id = generateId();
        if (record.createdAt == 0L) record.createdAt = System.currentTimeMillis();
        String ts = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date(record.createdAt));
        String safeTitle = (record.title == null || record.title.trim().isEmpty()) ? "game" : record.title.replaceAll("[^a-zA-Z0-9-_]", "_");
        File out = new File(HISTORY_DIR, ts + "-" + safeTitle + "-" + record.id + ".json");
        String json = toJson(record);
        try (OutputStream os = new FileOutputStream(out)) {
            os.write(json.getBytes(StandardCharsets.UTF_8));
        }
        return out;
    }

    public static List<File> listGames() {
        ensureDir();
        File[] files = HISTORY_DIR.listFiles((dir, name) -> name.toLowerCase().endsWith(".json"));
        List<File> res = new ArrayList<>();
        if (files != null) {
            for (File f : files) res.add(f);
            res.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        }
        return res;
    }

    public static GameRecord loadGame(File file) throws IOException {
        byte[] data;
        try (InputStream is = new FileInputStream(file)) {
            data = is.readAllBytes();
        }
        String s = new String(data, StandardCharsets.UTF_8);
        return fromJson(s);
    }

    // Minimal JSON writer tailored to our schema
    private static String esc(String s) {
        if (s == null) return "null";
        StringBuilder b = new StringBuilder();
        b.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c == '\n') b.append("\\n");
            else if (c == '\r') b.append("\\r");
            else if (c == '\t') b.append("\\t");
            else b.append(c);
        }
        b.append('"');
        return b.toString();
    }

    private static String toJson(GameRecord rec) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"id\": ").append(esc(rec.id)).append(",\n");
        sb.append("  \"title\": ").append(esc(rec.title == null ? "" : rec.title)).append(",\n");
        sb.append("  \"createdAt\": ").append(rec.createdAt).append(",\n");
        sb.append("  \"mode\": ").append(esc(rec.mode == null ? "" : rec.mode)).append(",\n");
        sb.append("  \"humanIsWhite\": ").append(rec.humanIsWhite).append(",\n");
        sb.append("  \"result\": ").append(esc(rec.result == null ? "" : rec.result)).append(",\n");
        sb.append("  \"moves\": [\n");
        for (int i = 0; i < rec.moves.size(); i++) {
            MoveRecord m = rec.moves.get(i);
            sb.append("    {");
            sb.append("\"from\":[").append(m.fromCol).append(',').append(m.fromRow).append("]");
            sb.append(",\"to\":[").append(m.toCol).append(',').append(m.toRow).append("]");
            sb.append(",\"piece\":").append(esc(m.piece));
            sb.append(",\"capture\":").append(m.capture == null ? "null" : esc(m.capture));
            sb.append(",\"promotion\":").append(m.promotion == null ? "null" : esc(m.promotion));
            sb.append(",\"castle\":").append(esc(m.castle == null ? "" : m.castle));
            sb.append(",\"enPassant\":").append(m.enPassant);
            sb.append("}");
            if (i + 1 < rec.moves.size()) sb.append(',');
            sb.append("\n");
        }
        sb.append("  ]\n");
        sb.append("}\n");
        return sb.toString();
    }

    // Minimal JSON parser tailored to our schema (assumes well-formed JSON produced by toJson)
    private static GameRecord fromJson(String s) {
        GameRecord rec = new GameRecord();
        rec.id = extractString(s, "\"id\"\\s*:\\s*\"(.*?)\"");
        rec.title = extractString(s, "\"title\"\\s*:\\s*\"(.*?)\"");
        String createdAtStr = extractString(s, "\"createdAt\"\\s*:\\s*(\\d+)");
        rec.createdAt = createdAtStr == null ? 0L : Long.parseLong(createdAtStr);
        rec.mode = extractString(s, "\"mode\"\\s*:\\s*\"(.*?)\"");
        String h = extractString(s, "\"humanIsWhite\"\\s*:\\s*(true|false)");
        rec.humanIsWhite = "true".equals(h);
        rec.result = extractString(s, "\"result\"\\s*:\\s*\"(.*?)\"");

        // Moves
        Pattern p = Pattern.compile("\\{\\s*\\\"from\\\"\\s*:\\s*\\[(\\d+),(\\d+)\\]\\s*,\\s*\\\"to\\\"\\s*:\\s*\\[(\\d+),(\\d+)\\]\\s*,\\s*\\\"piece\\\"\\s*:\\s*\\\"([^\\\"]*)\\\"\\s*,\\s*\\\"capture\\\"\\s*:\\s*(null|\\\"[^\\\"]*\\\")\\s*,\\s*\\\"promotion\\\"\\s*:\\s*(null|\\\"[^\\\"]*\\\")\\s*,\\s*\\\"castle\\\"\\s*:\\s*\\\"([^\\\"]*)\\\"\\s*,\\s*\\\"enPassant\\\"\\s*:\\s*(true|false)\\s*\\}");
        Matcher m = p.matcher(s);
        while (m.find()) {
            MoveRecord mr = new MoveRecord();
            mr.fromCol = Integer.parseInt(m.group(1));
            mr.fromRow = Integer.parseInt(m.group(2));
            mr.toCol = Integer.parseInt(m.group(3));
            mr.toRow = Integer.parseInt(m.group(4));
            mr.piece = m.group(5);
            String cap = m.group(6);
            if (cap != null && cap.startsWith("\"")) cap = cap.substring(1, cap.length() - 1);
            mr.capture = "null".equals(cap) ? null : cap;
            String prom = m.group(7);
            if (prom != null && prom.startsWith("\"")) prom = prom.substring(1, prom.length() - 1);
            mr.promotion = "null".equals(prom) ? null : prom;
            mr.castle = m.group(8);
            mr.enPassant = "true".equals(m.group(9));
            rec.moves.add(mr);
        }
        return rec;
    }

    private static String extractString(String s, String pattern) {
        Pattern p = Pattern.compile(pattern, Pattern.DOTALL);
        Matcher m = p.matcher(s);
        if (m.find()) {
            return m.group(1);
        }
        return null;
    }
}

