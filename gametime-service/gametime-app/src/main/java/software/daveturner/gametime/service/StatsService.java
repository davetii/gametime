package software.daveturner.gametime.service;

import software.daveturner.gametime.model.GameHighCategory;
import software.daveturner.gametime.model.GameHighs;
import software.daveturner.gametime.model.GameLogEntry;
import software.daveturner.gametime.model.LeaderBoard;
import software.daveturner.gametime.model.LeaderCategory;
import software.daveturner.gametime.model.PlayerStats;
import software.daveturner.gametime.model.TeamStats;

import java.util.List;

/** Aggregates over box_score ⋈ game (decisions.md #045 C); never reads game_event. */
public interface StatsService {

    PlayerStats getPlayerStats(String playerId);

    List<GameLogEntry> getPlayerGameLog(String playerId);

    TeamStats getTeamStats(String teamId);

    LeaderBoard getLeaders(LeaderCategory category, Integer limit);

    GameHighs getGameHighs(GameHighCategory category, Integer limit);
}
