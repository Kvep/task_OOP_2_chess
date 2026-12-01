package chess.console;

import chess.bot.ChessBot;
import chess.engine.*;
import chess.history.*;
import chess.model.*;
import chess.persistence.GameSerializer;
import chess.persistence.SanGameRecord;
import chess.persistence.SanNotation;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

/**
 * Консольный интерфейс шахматной игры.
 *
 * Не содержит правил движения фигур: все ходы проверяет ChessEngine.
 */
public class ChessConsole {

    private final Scanner scanner;
    private final GameController controller;
    private final GameHistory history;

    private final GameSerializer serializer;
    private final SanGameRecord sanRecord;

    private final ChessBot bot;
    private final Color botColor;

    /**
     * Создаёт консоль без бота (играют два человека).
     */
    public ChessConsole() {
        this(new Scanner(System.in), null);
    }

    /**
     * Создаёт консоль с возможностью игры против бота.
     *
     * @param scanner  сканер для чтения ввода
     * @param botColor цвет бота или null, если бот не нужен
     */
    public ChessConsole(Scanner scanner, Color botColor) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner cannot be null");
        }

        this.scanner = scanner;
        this.controller = new GameController();
        this.history = new GameHistory();

        this.serializer = new GameSerializer();
        this.sanRecord = new SanGameRecord();

        this.botColor = botColor;
        this.bot = botColor == null ? null : new ChessBot(botColor, 42L);
    }

    /**
     * Запускает основной цикл игры.
     */
    public void run() {
        System.out.println("Chess game");
        printHelp();

        while (!controller.getState().isGameOver()) {
            System.out.println();
            System.out.println(controller.getState().getBoard());
            System.out.println(
                    "Turn: " + controller.getState().getCurrentPlayer()
            );

            if (bot != null
                    && controller.getState().getCurrentPlayer() == botColor) {
                makeBotMove();
                continue;
            }

            System.out.print("> ");

            if (!scanner.hasNextLine()) {
                break;
            }

            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            if (handleCommand(input)) {
                continue;
            }

            try {
                Move move = parseMove(input);
                MoveCommand command = new MoveCommand(controller, move);

                history.execute(command);

                for (GameEvent event : command.getEvents()) {
                    System.out.println(event.message());
                }

                System.out.println("SAN: " + command.getSan());

            } catch (IllegalArgumentException
                     | IllegalStateException exception) {
                System.out.println("Error: " + exception.getMessage());
            }
        }

        System.out.println(controller.getState().getBoard());
        System.out.println("Game finished: " + controller.getState().getResult());
    }

    private boolean handleCommand(String input) {
        String[] parts = input.split("\\s+", 2);
        String command = parts[0].toLowerCase();

        switch (command) {
            case "quit", "exit" -> {
                System.out.println("Game stopped.");
                System.exit(0);
                return true;
            }

            case "help" -> {
                printHelp();
                return true;
            }

            case "undo" -> {
                if (!history.undo()) {
                    System.out.println("Nothing to undo.");
                }
                return true;
            }

            case "redo" -> {
                if (!history.redo()) {
                    System.out.println("Nothing to redo.");
                }
                return true;
            }

            case "moves" -> {
                System.out.println(String.join(
                        " ",
                        history.getSanMoves()
                ));
                return true;
            }

            case "save" -> {
                if (parts.length < 2) {
                    System.out.println("Usage: save filename.json");
                    return true;
                }

                save(parts[1]);
                return true;
            }

            case "load" -> {
                if (parts.length < 2) {
                    System.out.println("Usage: load filename.json");
                    return true;
                }

                load(parts[1]);
                return true;
            }

            case "save-san" -> {
                if (parts.length < 2) {
                    System.out.println("Usage: save-san filename.pgn");
                    return true;
                }

                saveSan(parts[1]);
                return true;
            }

            default -> {
                return false;
            }
        }
    }

    private Move parseMove(String input) {
        ChessEngine engine = controller.getEngine();

        // Сначала пробуем SAN.
        try {
            return SanNotation.parse(input, engine);
        } catch (IllegalArgumentException ignored) {
            // Затем пробуем координатную запись.
        }

        String value = input.toLowerCase();

        if (!value.matches("[a-h][1-8][a-h][1-8][qrbn]?")) {
            throw new IllegalArgumentException(
                    "Use SAN or coordinate notation, e.g. e2e4 or Nf3"
            );
        }

        Position from = Position.fromAlgebraic(value.substring(0, 2));
        Position to = Position.fromAlgebraic(value.substring(2, 4));

        String promotionText = value.length() == 5
                ? value.substring(4)
                : null;

        for (Move move : engine.getLegalMoves()) {
            if (!move.from().equals(from) || !move.to().equals(to)) {
                continue;
            }

            if (promotionText == null) {
                if (move.promotion() == null) {
                    return move;
                }
            } else {
                String expected = switch (move.promotion()) {
                    case QUEEN -> "q";
                    case ROOK -> "r";
                    case BISHOP -> "b";
                    case KNIGHT -> "n";
                    default -> "";
                };

                if (promotionText.equals(expected)) {
                    return move;
                }
            }
        }

        throw new IllegalArgumentException("Illegal move: " + input);
    }

    private void makeBotMove() {
        Move move = bot.chooseMove(controller.getEngine(), 3);

        if (move == null) {
            return;
        }

        MoveCommand command = new MoveCommand(controller, move);
        history.execute(command);

        System.out.println("Bot: " + command.getSan());

        for (GameEvent event : command.getEvents()) {
            System.out.println(event.message());
        }
    }

    private void save(String fileName) {
        try {
            serializer.save(
                    controller.getState(),
                    Path.of(fileName)
            );
            System.out.println("Game saved.");
        } catch (IOException exception) {
            System.out.println("Save error: " + exception.getMessage());
        }
    }

    private void load(String fileName) {
        try {
            GameState loaded = serializer.load(Path.of(fileName));
            controller.setState(loaded);
            history.clear();
            System.out.println("Game loaded.");
        } catch (IOException exception) {
            System.out.println("Load error: " + exception.getMessage());
        }
    }

    private void saveSan(String fileName) {
        try {
            sanRecord.save(
                    history.getSanMoves(),
                    Path.of(fileName)
            );
            System.out.println("SAN game saved.");
        } catch (IOException exception) {
            System.out.println("SAN save error: " + exception.getMessage());
        }
    }

    private void printHelp() {
        System.out.println("""
            Commands:
            e2e4 coordinate move
            Nf3 SAN move
            undo undo last move
            redo redo move
            moves show SAN history
            save file save current position to JSON
            load file load position from JSON
            save-san file save SAN move history
            help show commands
            quit exit
            """);
    }
}