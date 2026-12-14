package chess.tournament;

import chess.model.Color;

/**
 * Фабрика создания экземпляров ботов.
 */
public interface BotFactory {

    /**
     * Создаёт нового бота.
     *
     * @param color цвет, за который играет бот
     * @param seed зерно генератора случайных чисел
     * @return новый экземпляр стратегии
     */
    BotStrategy create(Color color, long seed);

    /**
     * Возвращает название бота.
     *
     * @return название стратегии
     */
    String getName();
}