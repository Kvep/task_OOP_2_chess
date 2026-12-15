package chess.tournament;

import chess.bot.ChessBot;
import chess.model.Color;

/**
 * Создаёт экземпляры существующего шахматного бота,
 * конкретная реализация интерфейса BotFactory
 * Реализация отвечает за создание экземпляров шахматного бота ChessBot
 */
public class ChessBotFactory implements BotFactory {

    private final String name;
    private final int depth;

    public ChessBotFactory(String name, int depth) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Bot name cannot be empty"
            );
        }

        if (depth < 1) {
            throw new IllegalArgumentException(
                    "Search depth must be positive"
            );
        }

        this.name = name;
        this.depth = depth;
    }

    @Override
    public BotStrategy create(Color color, long seed) {
        ChessBot bot = new ChessBot(color, seed);

        return new BotStrategy() {
            @Override
            public chess.model.Move chooseMove(
                    chess.engine.ChessEngine engine,
                    int ignoredDepth
            ) {
                return bot.chooseMove(engine, depth);
            }

            @Override
            public String getName() {
                return name;
            }
        };
    }

    @Override
    public String getName() {
        return name;
    }
}