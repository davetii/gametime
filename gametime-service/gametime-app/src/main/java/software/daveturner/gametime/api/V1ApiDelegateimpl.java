package software.daveturner.gametime.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import software.daveturner.gametime.exception.ResourceNotFoundException;
import software.daveturner.gametime.model.GameEvent;
import software.daveturner.gametime.model.GameHighCategory;
import software.daveturner.gametime.model.GameHighs;
import software.daveturner.gametime.model.GameLogEntry;
import software.daveturner.gametime.model.GameResult;
import software.daveturner.gametime.model.LeaderBoard;
import software.daveturner.gametime.model.LeaderCategory;
import software.daveturner.gametime.model.LineupRequest;
import software.daveturner.gametime.model.Player;
import software.daveturner.gametime.model.PlayerStats;
import software.daveturner.gametime.model.PlayerTransaction;
import software.daveturner.gametime.model.SimulateGameRequest;
import software.daveturner.gametime.model.Team;
import software.daveturner.gametime.model.TeamStats;
import software.daveturner.gametime.service.GametimeService;
import software.daveturner.gametime.service.StatsService;

import java.util.List;
import java.util.Optional;

@RestController
public class V1ApiDelegateimpl implements V1ApiDelegate {

    private final GametimeService service;
    private final StatsService stats;

    public V1ApiDelegateimpl(GametimeService service, StatsService stats) {
        this.service = service;
        this.stats = stats;
    }

    @Override
    public ResponseEntity<List<Team>> fetchLeaguev1() {
        return ResponseEntity.ok(service.getLeague());
    }

    @Override
    public ResponseEntity<Player> readPlayer(String playerId) {
        Optional<Player> p = Optional.ofNullable(service.getPlayer(playerId)
                .orElseThrow(() -> new ResourceNotFoundException()));
        return ResponseEntity.ok(p.get());
    }

    @Override
    public ResponseEntity<Team> fetchTeam(String teamId) {
        Optional<Team> t = Optional.ofNullable(service.getTeam(teamId)
                .orElseThrow(() -> new ResourceNotFoundException()));
        return ResponseEntity.ok(t.get());
    }

    @Override
    public ResponseEntity<Player> createPlayer(Player player) {
        return ResponseEntity.ok(service.createPlayer(player));
    }

    @Override
    public ResponseEntity<Player> updatePlayer(Player player) {
        return ResponseEntity.ok(service.updatePlayer(player));
    }

    @Override
    public ResponseEntity<Void> addPlayerToTeam(String teamId, String playerId) {
        service.addPlayerToTeam(teamId, playerId);
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<List<PlayerTransaction>> fetchPlayerHistory(String playerId) {
        return ResponseEntity.ok(service.getPlayerHistory(playerId));
    }

    @Override
    public ResponseEntity<Team> setLineup(String teamId, LineupRequest lineupRequest) {
        return ResponseEntity.ok(service.setLineup(teamId, lineupRequest));
    }

    @Override
    public ResponseEntity<Void> removePlayerFromTeam(String teamId, String playerId) {
        service.removePlayerFromTeam(teamId, playerId);
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<GameResult> simulateGame(SimulateGameRequest simulateGameRequest) {
        return ResponseEntity.ok(service.simulateGame(
                simulateGameRequest.getHomeTeamId(),
                simulateGameRequest.getAwayTeamId(),
                simulateGameRequest.getSeed()));
    }

    @Override
    public ResponseEntity<GameResult> fetchGame(String gameId) {
        return ResponseEntity.ok(service.getGame(gameId));
    }

    @Override
    public ResponseEntity<List<GameEvent>> fetchPlayByPlay(String gameId) {
        return ResponseEntity.ok(service.getPlayByPlay(gameId));
    }

    @Override
    public ResponseEntity<PlayerStats> fetchPlayerStats(String playerId) {
        return ResponseEntity.ok(stats.getPlayerStats(playerId));
    }

    @Override
    public ResponseEntity<List<GameLogEntry>> fetchPlayerGameLog(String playerId) {
        return ResponseEntity.ok(stats.getPlayerGameLog(playerId));
    }

    @Override
    public ResponseEntity<TeamStats> fetchTeamStats(String teamId) {
        return ResponseEntity.ok(stats.getTeamStats(teamId));
    }

    @Override
    public ResponseEntity<LeaderBoard> fetchLeaders(LeaderCategory category, Integer limit) {
        return ResponseEntity.ok(stats.getLeaders(category, limit));
    }

    @Override
    public ResponseEntity<GameHighs> fetchGameHighs(GameHighCategory category, Integer limit) {
        return ResponseEntity.ok(stats.getGameHighs(category, limit));
    }

}
