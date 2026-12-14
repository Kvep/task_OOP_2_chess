
package chess.persistence;

import chess.engine.GameEvent;
import chess.model.Move;
import chess.tournament.TournamentStanding;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO для хранения результатов турнира.
 */
public class TournamentSaveData {

    public long seed;

    public List<TournamentGameData> games =
            new ArrayList<>();

    public List<TournamentStanding> standings =
            new ArrayList<>();

    public TournamentSaveData() {
    }

    public static class TournamentGameData {

        public String whiteBot;
        public String blackBot;

        public String result;

        public long seed;

        public int plies;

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
