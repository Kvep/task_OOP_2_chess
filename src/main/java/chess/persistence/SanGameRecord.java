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
 * Сохраняет, загружает и воспроизводит шахматные партии в нотации SAN.
 *
 * <p>SAN (Standard Algebraic Notation) — стандартная алгебраическая
 * шахматная нотация. Например, e4 означает ход пешкой на e4,
 * Nf3 — ход конём на f3, а O-O — короткую рокировку.</p>
 *
 * <p>Класс позволяет записать последовательность ходов в текстовый файл,
 * прочитать её обратно и воспроизвести партию с начальной позиции.</p>
 */
public class SanGameRecord {

    /**
     * Сохраняет последовательность ходов в текстовый SAN-файл.
     *
     * <p>Перед каждым ходом белых добавляется номер полного хода.
     * Например, последовательность может выглядеть так:
     * 1. e4 e5 2. Nf3 Nc6.</p>
     *
     * <p>Если родительские папки файла отсутствуют, они создаются.</p>
     *
     * @param sanMoves список ходов в SAN-нотации
     * @param path путь к файлу, в который нужно сохранить партию
     * @throws IllegalArgumentException если список ходов или путь равны null
     * @throws IOException если произошла ошибка при создании папок
     *                     или записи файла
     */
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

        // Добавляем номер полного хода перед каждым ходом белых.
        for (int i = 0; i < sanMoves.size(); i++) {
            if (i % 2 == 0) {
                content.append(i / 2 + 1).append(". ");
            }

            content.append(sanMoves.get(i)).append(' ');
        }

        // Убираем лишний пробел в конце и записываем текст в файл.
        Files.writeString(path, content.toString().trim());
    }

    /**
     * Загружает последовательность SAN-ходов из текстового файла.
     *
     * <p>При чтении удаляются номера ходов и обозначения результата
     * партии. В возвращаемом списке остаются только сами ходы.</p>
     *
     * @param path путь к SAN-файлу
     * @return неизменяемый список загруженных SAN-ходов
     * @throws IOException если файл не существует или не может быть прочитан
     */
    public List<String> load(Path path) throws IOException {
        if (path == null || !Files.exists(path)) {
            throw new IOException("SAN file does not exist: " + path);
        }

        String content = Files.readString(path).trim();

        if (content.isEmpty()) {
            return List.of();
        }

        List<String> result = new ArrayList<>();

        // Разделяем содержимое файла по пробельным символам.
        for (String token : content.split("\\s+")) {

            // Пропускаем номера ходов: 1., 2., 3. и так далее.
            if (token.matches("\\d+\\.")) {
                continue;
            }

            // Пропускаем обозначения результата партии.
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
     * Воспроизводит партию по списку SAN-ходов.
     *
     * <p>Создаётся новая партия с начальной позиции.
     * Каждый ход преобразуется из SAN в объект {@link Move},
     * после чего применяется к текущему состоянию партии.</p>
     *
     * <p>Если очередной ход не соответствует допустимым ходам
     * текущей позиции, метод выбрасывает исключение.</p>
     *
     * @param sanMoves последовательность ходов в SAN-нотации
     * @return состояние партии после выполнения всех ходов
     * @throws IllegalArgumentException если список ходов равен null
     * @throws IllegalArgumentException если один из ходов некорректен
     */
    public GameState replay(List<String> sanMoves) {
        if (sanMoves == null) {
            throw new IllegalArgumentException("Moves cannot be null");
        }

        GameState state = new GameState();

        // Последовательно применяем каждый ход к текущей позиции.
        for (String san : sanMoves) {
            ChessEngine engine = new ChessEngine(state);

            // Находим соответствующий объект Move среди допустимых ходов.
            Move move = SanNotation.parse(san, engine);

            // Выполняем найденный ход и изменяем состояние партии.
            engine.makeMove(move);
        }

        return state;
    }
}