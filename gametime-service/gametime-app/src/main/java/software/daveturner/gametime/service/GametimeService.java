package software.daveturner.gametime.service;

import software.daveturner.gametime.model.GameEvent;
import software.daveturner.gametime.model.GameResult;
import software.daveturner.gametime.model.LineupRequest;
import software.daveturner.gametime.model.Player;
import software.daveturner.gametime.model.PlayerTransaction;
import software.daveturner.gametime.model.Team;

import java.util.List;
import java.util.Optional;

public interface GametimeService {
    List<Team> getLeague();
    Optional<Player> getPlayer(String playerId);
    Optional<Team> getTeam(String teamId);
    Player createPlayer(Player player);
    Player updatePlayer(Player player);
    void addPlayerToTeam(String teamId, String playerId);
    List<PlayerTransaction> getPlayerHistory(String playerId);
    Team setLineup(String teamId, LineupRequest request);
    void removePlayerFromTeam(String teamId, String playerId);
    GameResult simulateGame(String homeTeamId, String awayTeamId, Long seed);
    GameResult getGame(String gameId);
    List<GameEvent> getPlayByPlay(String gameId);
}
