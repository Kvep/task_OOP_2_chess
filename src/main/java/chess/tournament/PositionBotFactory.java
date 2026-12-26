
package chess.tournament;

import chess.bot.ChessBot;
import chess.bot.PositionAwareMoveEvaluator;
import chess.model.Color;

public class PositionBotFactory implements BotFactory {

    @Override
    public BotStrategy create(Color color, long seed) {

        ChessBot bot = new ChessBot(
                color,
                new PositionAwareMoveEvaluator(),
                seed
        );

        return new BotStrategy() {
            @Override
            public chess.model.Move chooseMove(
                    chess.engine.ChessEngine engine,
                    int depth
            ) {
                return bot.chooseMove(engine, depth);
            }

            @Override
            public String getName() {
                return "Position";
            }
        };
    }

    @Override
    public String getName() {
        return "Position";
    }
}
