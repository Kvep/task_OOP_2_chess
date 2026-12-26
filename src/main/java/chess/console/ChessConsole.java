package chess.console;

import chess.bot.ChessBot;
import chess.engine.*;
import chess.history.*;
import chess.model.*;
import chess.persistence.GamePersistenceService;
import chess.persistence.*;

import java.io.IOException;
import java.nio.file.Path;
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

    private ChessBot bot;
    private Color botColor;
    private long seed;
    private GameState initialState;
    private final GamePersistenceService persistence =
            new GamePersistenceService();
    private boolean running = true;
    private boolean skipBotTurnOnce = false;

    /**
     * Создаёт консоль без бота.
     */
    public ChessConsole() {
        this(new Scanner(System.in), null, 42L);
    }

    /**
     * Совместимый конструктор.
     */
    public ChessConsole(
            Scanner scanner,
            Color botColor
    ) {
        this(scanner, botColor, 42L);
    }

    /**
     * Создаёт консоль с заданным seed.
     */
    public ChessConsole(
            Scanner scanner,
            Color botColor,
            long seed
    ) {
        if (scanner == null) {
            throw new IllegalArgumentException(
                    "Scanner cannot be null"
            );
        }

        this.scanner = scanner;
        this.controller = new GameController();
        this.history = new GameHistory();

        this.serializer = new GameSerializer();
        this.sanRecord = new SanGameRecord();

        this.botColor = botColor;
        this.seed = seed;

        this.bot = botColor == null
                ? null
                : new ChessBot(botColor, seed);

        this.initialState = controller.getState().copy();
    }


    /**
     * Запускает основной цикл игры.
     */
    public void run() {
        System.out.println("Chess game");
        printHelp();

        boolean finishMessageShown = false;

        while (running) {
            GameState state = controller.getState();

            if (state.isGameOver()) {
                if (!finishMessageShown) {
                    System.out.println(state.getBoard());
                    System.out.println(
                            "Game finished: " + state.getResult()
                    );
                    finishMessageShown = true;
                }
            } else {
                finishMessageShown = false;

                System.out.println();
                System.out.println(state.getBoard());
                System.out.println("Turn: " + state.getCurrentPlayer());

                if (bot != null
                        && state.getCurrentPlayer() == botColor) {

                    if (skipBotTurnOnce) {
                        skipBotTurnOnce = false;
                    } else {
                        makeBotMove();
                        continue;
                    }
                }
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

            if (controller.getState().isGameOver()) {
                System.out.println(
                        "Game is finished. Load another game or exit."
                );
                continue;
            }

            try {
                Move move = parseMove(input);

                MoveCommand command =
                        new MoveCommand(controller, move);

                history.execute(command);

                for (GameEvent event : command.getEvents()) {
                    System.out.println(event.message());
                }

                System.out.println("SAN: " + command.getSan());

            } catch (IllegalArgumentException
                     | IllegalStateException exception) {
                System.out.println(
                        "Error: " + exception.getMessage()
                );
            }
        }
    }

    private boolean handleCommand(String input) {
        String[] parts = input.trim().split("\\s+", 2);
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
                } else {
                    skipBotTurnOnce = true;
                    System.out.println("Move undone.");
                }
                return true;
            }

            case "redo" -> {
                if (!history.redo()) {
                    System.out.println("Nothing to redo.");
                } else {
                    System.out.println("Move restored.");
                }
                return true;
            }

            case "moves" -> {
                System.out.println(String.join(" ", history.getSanMoves()));
                return true;
            }

            case "save" -> {
                if (parts.length < 2) {
                    System.out.println("Usage: save filename.json");
                } else {
                    save(parts[1]);
                }
                return true;
            }

            case "load" -> {
                if (parts.length < 2) {
                    System.out.println("Usage: load filename.json");
                } else {
                    load(parts[1]);
                }
                return true;
            }

            case "save-san" -> {
                if (parts.length < 2) {
                    System.out.println("Usage: save-san filename.pgn");
                } else {
                    saveSan(parts[1]);
                }
                return true;
            }

            case "load-san" -> {
                if (parts.length < 2) {
                    System.out.println("Usage: load-san filename.pgn");
                } else {
                    loadSan(parts[1]);
                }
                return true;
            }

            case "save-full", "save-game" -> {
                if (parts.length < 2) {
                    System.out.println("Usage: save-full filename.json");
                } else {
                    saveFull(parts[1]);
                }
                return true;
            }

            case "load-full", "load-game" -> {
                if (parts.length < 2) {
                    System.out.println("Usage: load-full filename.json");
                } else {
                    loadFull(parts[1]);
                }
                return true;
            }

            case "bot-vs-bot" -> {
                playBotVsBot();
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

        Move move = bot.chooseMove(
                controller.getEngine(),
                3
        );

        if (move == null) {
            return;
        }

        MoveCommand command =
                new MoveCommand(controller, move);

        history.execute(command);

        System.out.println(
                "Bot: " + command.getSan()
        );

        for (GameEvent event : command.getEvents()) {
            System.out.println(event.message());
        }
    }

    private void playBotVsBot() {
        System.out.println("Starting Bot vs Bot game...");

        // Отдельная партия, не затрагивающая текущую игру.
        GameController botController = new GameController();
        GameHistory botHistory = new GameHistory();

        // Создаём двух ботов с разными цветами и seed.
        ChessBot whiteBot = new ChessBot(Color.WHITE, seed);
        ChessBot blackBot = new ChessBot(Color.BLACK, seed + 1);

        int moveNumber = 1;

        while (!botController.getState().isGameOver()) {

            GameState state = botController.getState();

            ChessBot activeBot =
                    state.getCurrentPlayer() == Color.WHITE
                            ? whiteBot
                            : blackBot;

            String color =
                    state.getCurrentPlayer() == Color.WHITE
                            ? "White"
                            : "Black";

            // Бот выбирает ход с глубиной поиска 3.
            Move move = activeBot.chooseMove(
                    botController.getEngine(),
                    3
            );

            if (move == null) {
                System.out.println("No legal moves available.");
                break;
            }

            // Выполняем ход через историю.
            MoveCommand command =
                    new MoveCommand(botController, move);

            botHistory.execute(command);

            System.out.println(
                    moveNumber + ". " + color + ": " + command.getSan()
            );

            for (GameEvent event : command.getEvents()) {
                System.out.println(event.message());
            }

            if (state.getCurrentPlayer() == Color.BLACK) {
                moveNumber++;
            }
        }

        System.out.println();
        System.out.println("========== GAME OVER ==========");
        System.out.println(botController.getState().getBoard());

        System.out.println(
                "Result: " + botController.getState().getResult()
        );

        System.out.println("Full move history:");

        System.out.println(
                String.join(" ", botHistory.getSanMoves())
        );

        System.out.println("===============================");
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
            initialState = loaded.copy();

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

    private void loadSan(String fileName) {
        try {
            // Читаем SAN-ходы из файла.
            var sanMoves = sanRecord.load(Path.of(fileName));

            // Создаём новую начальную позицию.
            GameState newState = new GameState();

            controller.setState(newState);
            history.clear();
            initialState = newState.copy();

            // Последовательно воспроизводим все ходы.
            for (String san : sanMoves) {
                ChessEngine engine = controller.getEngine();

                Move move = SanNotation.parse(san, engine);

                MoveCommand command =
                        new MoveCommand(controller, move);

                history.execute(command);
            }

            System.out.println("SAN game loaded successfully.");
            System.out.println("Moves restored: " + history.size());

        } catch (IOException
                 | IllegalArgumentException
                 | IllegalStateException exception) {

            System.out.println(
                    "SAN load error: " + exception.getMessage()
            );
        }
    }

    private void loadFull(String fileName) {

        try {
            // Загружаем JSON.
            GameSaveData data =
                    persistence.load(Path.of(fileName));

            // Проверяем возможность воспроизведения партии.
            if (!persistence.verifyReplay(data)) {
                throw new IOException(
                        "Replay does not match saved state"
                );
            }

            // Восстанавливаем начальную позицию.
            GameSerializer stateSerializer =
                    new GameSerializer();

            GameState loadedInitialState =
                    stateSerializer.fromJson(
                            data.getInitialStateJson()
                    );

            // Определяем режим игры.
            boolean whiteIsBot =
                    "Bot".equalsIgnoreCase(data.getWhitePlayer());

            boolean blackIsBot =
                    "Bot".equalsIgnoreCase(data.getBlackPlayer());

            if (whiteIsBot && blackIsBot) {
                throw new IOException(
                        "Both players cannot be bots"
                );
            }

            // Сначала проверяем всю историю на отдельном контроллере.
            GameController testController =
                    new GameController();

            testController.setState(loadedInitialState.copy());

            GameHistory testHistory = new GameHistory();

            for (SavedMove saved : data.getMoves()) {

                Position from =
                        Position.fromAlgebraic(saved.from());

                Position to =
                        Position.fromAlgebraic(saved.to());

                chess.pieces.PieceType promotion =
                        saved.promotion() == null
                                ? null
                                : chess.pieces.PieceType.valueOf(
                                saved.promotion()
                        );

                Move move = new Move(
                        from,
                        to,
                        promotion
                );

                testHistory.execute(
                        new MoveCommand(testController, move)
                );
            }

            // Проверяем совпадение восстановленной позиции.
            String replayedJson =
                    stateSerializer.toJson(
                            testController.getState()
                    );

            String savedJson =
                    stateSerializer.toJson(
                            stateSerializer.fromJson(
                                    data.getCurrentStateJson()
                            )
                    );

            if (!replayedJson.equals(savedJson)) {
                throw new IOException(
                        "Restored position does not match saved position"
                );
            }

            // Только после успешной проверки меняем текущую игру.
            initialState = loadedInitialState.copy();

            controller.setState(initialState.copy());

            history.clear();

            for (SavedMove saved : data.getMoves()) {

                Position from =
                        Position.fromAlgebraic(saved.from());

                Position to =
                        Position.fromAlgebraic(saved.to());

                chess.pieces.PieceType promotion =
                        saved.promotion() == null
                                ? null
                                : chess.pieces.PieceType.valueOf(
                                saved.promotion()
                        );

                Move move = new Move(
                        from,
                        to,
                        promotion
                );

                history.execute(
                        new MoveCommand(controller, move)
                );
            }

            // Восстанавливаем seed.
            seed = data.getSeed();

            // Восстанавливаем бота.
            if (whiteIsBot) {
                botColor = Color.WHITE;
            } else if (blackIsBot) {
                botColor = Color.BLACK;
            } else {
                botColor = null;
            }

            bot = botColor == null
                    ? null
                    : new ChessBot(botColor, seed);

            System.out.println(
                    "Full game restored successfully."
            );

            System.out.println(
                    "Moves restored: " + history.size()
            );

            System.out.println(
                    "Current result: "
                            + controller.getState().getResult()
            );

        } catch (IOException
                 | IllegalArgumentException
                 | IllegalStateException exception) {

            System.out.println(
                    "Load error: " + exception.getMessage()
            );
        }
    }


    private void saveFull(String fileName) {

        try {

            persistence.save(
                    initialState,
                    controller.getState(),
                    history.getMoves(),
                    seed,
                    botColor == null
                            ? "Human"
                            : botColor == Color.WHITE
                            ? "Bot"
                            : "Human",
                    botColor == null
                            ? "Human"
                            : botColor == Color.BLACK
                            ? "Bot"
                            : "Human",
                    Path.of(System.getProperty("user.dir"), fileName)
            );

            System.out.println(
                    "Full game saved successfully."
            );

        } catch (IOException exception) {

            System.out.println(
                    "Save error: " + exception.getMessage()
            );
        }
    }


    private void printHelp() {
        System.out.println("""
        ==============================
              CHESS COMMANDS
        ==============================

        MOVES:
        e2e4                  coordinate move
        Nf3                   SAN move

        HISTORY:
        undo                  undo last move
        redo                  redo move
        moves                 show move history

        POSITION SAVE:
        save filename.json    save current position
        load filename.json    load current position

        FULL GAME SAVE:
        save-full file.json   save complete game
        load-full file.json   load complete game

        ALIASES:
        save-game file.json   save complete game
        load-game file.json   load complete game

        SAN:
        save-san file.pgn     save game in SAN notation
        load-san file.pgn     load game from SAN notation

        OTHER:
        help                  show commands
        quit                  exit
        bot-vs-bot            start bot vs bot game

        ==============================
        """);
    }
}