
package chess.persistence;

import chess.engine.GameEvent;
import chess.model.Move;
import chess.tournament.TournamentStanding;

import java.util.ArrayList;
import java.util.List;

/**
 * Объект для переноса и для хранения результатов турнира.
 * Задача — содержать информацию, которую нужно записать в JSON.
 */
public class TournamentSaveData {

    public long seed;

    public List<TournamentGameData> games =
            new ArrayList<>(); // сыгранные партии

    public List<TournamentStanding> standings =
            new ArrayList<>(); // Итоговая турнирная таблица

    public TournamentSaveData() {
    }

    // описывает одну партию внутри турнира
    public static class TournamentGameData {

        public String whiteBot;
        public String blackBot;

        public String result;

        public long seed;

        public int plies; // Количество полуходов

        public String terminationReason;

        public String finalStateJson;

        public List<Move> moves =
                new ArrayList<>();

        public List<List<GameEvent>> events =
                new ArrayList<>();

        public TournamentGameData() {
        }
    }
}
