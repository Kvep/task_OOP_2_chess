
package chess.persistence;

import chess.model.GameState;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class PersistenceDemo {

    public static void main(String[] args) throws Exception {

        GameSerializer serializer = new GameSerializer();

        // 1. Создаём Java-объект — состояние шахматной партии
        GameState original = new GameState();

        System.out.println("Исходное состояние:");
        System.out.println("Игрок: " + original.getCurrentPlayer());

        // 2. Java -> JSON
        String json = serializer.toJson(original);

        System.out.println("\nJava -> JSON:");
        System.out.println(json);

        // 3. JSON -> Java
        GameState restored = serializer.fromJson(json);

        System.out.println("\nJSON -> Java:");
        System.out.println("Игрок: " + restored.getCurrentPlayer());

        // 4. Сохраняем JSON в файл
        Path path = Path.of("saves/demo-state.json");

        serializer.save(original, path);

        System.out.println("\nФайл создан: " + Files.exists(path));
        System.out.println("Путь: " + path.toAbsolutePath());

        // 5. Читаем содержимое файла
        String fileContent = Files.readString(path);

        System.out.println("\nСодержимое JSON-файла:");
        System.out.println(fileContent);

        // 6. Загружаем состояние из файла
        GameState loaded = serializer.load(path);

        System.out.println("\nСостояние загружено из файла:");
        System.out.println("Игрок: " + loaded.getCurrentPlayer());

        // 7. Проверяем, что JSON из файла преобразовался обратно в Java
        String jsonFromFile = Files.readString(path);
        GameState restoredFromFile = serializer.fromJson(jsonFromFile);

        System.out.println("\nJSON из файла -> Java:");
        System.out.println("Игрок восстановленного объекта: "
                + restoredFromFile.getCurrentPlayer());

        // 8. Проверяем совпадение состояний
        System.out.println("Состояния совпадают: "
                + loaded.getCurrentPlayer().equals(restoredFromFile.getCurrentPlayer()));

        // 9. Файловый ввод-вывод без JSON

        SanGameRecord record = new SanGameRecord();

        // Указываем путь к PGN-файлу
        Path pgnPath = Path.of("saves/demo-game.pgn");

        // Создаём папку saves, если её ещё нет
        Files.createDirectories(pgnPath.getParent());

        // Данные для записи в файл
        List<String> moves = List.of("e4", "e5", "Nf3");

        // Записываем ходы в PGN-файл
        record.save(moves, pgnPath);

        System.out.println("\nФайловый ввод-вывод без JSON:");
        System.out.println("Файл создан: " + Files.exists(pgnPath));
        System.out.println("Путь к файлу: " + pgnPath.toAbsolutePath());

        // Считываем содержимое созданного файла
        String pgnContent = Files.readString(pgnPath);

        System.out.println("\nСодержимое PGN-файла:");
        System.out.println(pgnContent);

        // Загружаем ходы из файла
        List<String> loadedMoves = record.load(pgnPath);

        System.out.println("\nХоды, считанные из файла:");
        for (String move : loadedMoves) {
            System.out.println(move);
        }

        // Восстанавливаем шахматную партию по считанным ходам
        GameState replayed = record.replay(loadedMoves);

        System.out.println("\nСостояние партии восстановлено:");
        System.out.println("Текущий игрок: " + replayed.getCurrentPlayer());

    }
}