package chess.tournament;

import chess.engine.ChessEngine;
import chess.model.Move;

/**
 * Общий интерфейс стратегии шахматного бота.
 * Выбирает шахматные ходы. Отвечает за поведение объекта.
 * Принимает движок и глубину поиска. Возвращает Move
 */
public interface BotStrategy {

    /**
     * Выбирает следующий ход.
     *
     * @param engine текущий шахматный движок
     * @param depth глубина поиска
     * @return выбранный допустимый ход
     */
    Move chooseMove(ChessEngine engine, int depth);

    /**
     * Возвращает название стратегии.
     *
     * @return название бота
     */
    String getName();
}