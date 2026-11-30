package chess.persistence;

import chess.engine.ChessEngine;
import chess.model.GameState;
import chess.model.Move;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Чтение, запись и воспроизведение партии в SAN.
 */
public class SanGameRecord {

    public void save(List<String> sanMoves, Path path)
            throws IOException {

        if (sanMoves == null || path == null) {
            throw new IllegalArgumentException(
                    "Moves and path cannot be null"
            );
        }

        Path parent = path.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        StringBuilder content = new StringBuilder();

        for (int i = 0; i < sanMoves.size(); i++) {
            if (i % 2 == 0) {
                content.append(i / 2 + 1).append(". ");
            }

            content.append(sanMoves.get(i)).append(' ');
        }

        Files.writeString(path, content.toString().trim());
    }

    public List<String> load(Path path) throws IOException {
        if (path == null || !Files.exists(path)) {
            throw new IOException("SAN file does not exist: " + path);
        }

        String content = Files.readString(path).trim();

        if (content.isEmpty()) {
            return List.of();
        }

        List<String> result = new ArrayList<>();

        for (String token : content.split("\\s+")) {
            if (token.matches("\\d+\\.")) {
                continue;
            }

            if (token.equals("1-0")
                    || token.equals("0-1")
                    || token.equals("1/2-1/2")
                    || token.equals("*")) {
                continue;
            }

            result.add(token);
        }

        return List.copyOf(result);
    }

    /**
     * Повторяет партию с начальной позиции.
     */
    public GameState replay(List<String> sanMoves) {
        if (sanMoves == null) {
            throw new IllegalArgumentException("Moves cannot be null");
        }

        GameState state = new GameState();

        for (String san : sanMoves) {
            ChessEngine engine = new ChessEngine(state);
            Move move = SanNotation.parse(san, engine);
            engine.makeMove(move);
        }

        return state;
    }
}