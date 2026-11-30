package software.daveturner.gametime.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.daveturner.gametime.entity.BoxScoreEntity;
import software.daveturner.gametime.entity.GameEntity;
import software.daveturner.gametime.entity.LineupRole;
import software.daveturner.gametime.entity.PlayerEntity;
import software.daveturner.gametime.entity.PlayerTeamEntity;
import software.daveturner.gametime.entity.PlayerTeamHistEntity;
import software.daveturner.gametime.entity.TeamEntity;
import software.daveturner.gametime.entity.TransactionType;
import software.daveturner.gametime.exception.ResourceBadRequestException;
import software.daveturner.gametime.exception.ResourceConflictException;
import software.daveturner.gametime.exception.ResourceNotFoundException;
import software.daveturner.gametime.exception.ResourceUnprocessableException;
import software.daveturner.gametime.mapper.EntityMapper;
import software.daveturner.gametime.model.GameEvent;
import software.daveturner.gametime.model.GameResult;
import software.daveturner.gametime.model.LineupEntry;
import software.daveturner.gametime.model.LineupRequest;
import software.daveturner.gametime.model.Player;
import software.daveturner.gametime.model.PlayerTransaction;
import software.daveturner.gametime.model.Team;
import software.daveturner.gametime.repo.BoxScoreRepo;
import software.daveturner.gametime.repo.GameEventRepo;
import software.daveturner.gametime.repo.GameRepo;
import software.daveturner.gametime.repo.PlayerRepo;
import software.daveturner.gametime.repo.PlayerTeamHistRepo;
import software.daveturner.gametime.repo.PlayerTeamRepo;
import software.daveturner.gametime.repo.TeamRepo;
import software.daveturner.gametime.sim.GameSimulator;
import software.daveturner.gametime.sim.SimConfig;
import software.daveturner.gametime.sim.SimResult;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
@Transactional
public class GametimeServiceImp implements GametimeService {

    private final TeamRepo teamRepo;
    private final PlayerRepo playerRepo;
    private final PlayerTeamRepo playerTeamRepo;
    private final PlayerTeamHistRepo playerTeamHistRepo;
    private final GameRepo gameRepo;
    private final GameEventRepo gameEventRepo;
    private final BoxScoreRepo boxScoreRepo;
    private final GameSimulator gameSimulator;
    private final TeamQueryService teamQueryService;
    private final SimConfig simConfig;

    private final EntityMapper entityMapper;

    /** Fresh seeds for real games (#021 A); persisted so a game is reproducible (#024 B). */
    private final SecureRandom seedSource = new SecureRandom();

    /** Max players on the active roster (everything except MINORS). */
    static final int MAX_ACTIVE_ROSTER = 15;
    /** Max players in the minors. */
    static final int MAX_MINORS = 5;

    Comparator<Team> byConfById
            = Comparator.comparing(Team::getConference)
            .thenComparing(t -> t.getId().toString());

    public GametimeServiceImp(TeamRepo teamRepo, PlayerRepo playerRepo,
                              PlayerTeamRepo playerTeamRepo, PlayerTeamHistRepo playerTeamHistRepo,
                              GameRepo gameRepo, GameEventRepo gameEventRepo,
                              BoxScoreRepo boxScoreRepo, GameSimulator gameSimulator,
                              TeamQueryService teamQueryService, EntityMapper entityMapper,
                              SimConfig simConfig) {
        this.teamRepo = teamRepo;
        this.playerRepo = playerRepo;
        this.playerTeamRepo = playerTeamRepo;
        this.playerTeamHistRepo = playerTeamHistRepo;
        this.gameRepo = gameRepo;
        this.gameEventRepo = gameEventRepo;
        this.boxScoreRepo = boxScoreRepo;
        this.gameSimulator = gameSimulator;
        this.teamQueryService = teamQueryService;
        this.entityMapper = entityMapper;
        this.simConfig = simConfig;
    }

    @Override
    public List<Team> getLeague() {
        List<Team> teams = StreamSupport
                .stream(teamRepo.findAll().spliterator(), false)
                .map(teamQueryService::toTeamWithRoster)
                .collect(Collectors.toList());
        teams.sort(byConfById);
        return teams;
    }

    @Override
    public Optional<Player> getPlayer(String playerId) {
        return playerRepo.findById(playerId).map(this::toPlayerWithTeam);
    }

    @Override
    public Optional<Team> getTeam(String teamId) {
        return teamQueryService.getTeam(teamId);
    }

    @Override
    public Player createPlayer(Player player) {
        if (player.getId() == null || player.getId().isBlank()) {
            player.setId(UUID.randomUUID().toString());
        }
        PlayerEntity saved = playerRepo.save(entityMapper.mapPlayerToEntity(player));
        // a freshly created player is a free agent — no player_team row
        return toPlayerWithTeam(saved);
    }

    @Override
    public Player updatePlayer(Player player) {
        if (player.getId() == null || !playerRepo.existsById(player.getId())) {
            throw new ResourceNotFoundException();
        }
        // the player→team link lives in player_team, untouched by attribute updates
        PlayerEntity saved = playerRepo.save(entityMapper.mapPlayerToEntity(player));
        return toPlayerWithTeam(saved);
    }

    @Override
    public void addPlayerToTeam(String teamId, String playerId) {
        if (!teamRepo.existsById(teamId)) {
            throw new ResourceNotFoundException();
        }
        if (!playerRepo.existsById(playerId)) {
            throw new ResourceNotFoundException();
        }
        if (playerTeamRepo.existsById(playerId)) {
            throw new ResourceConflictException("Player already on a team");
        }
        // A signed free agent lands on the active roster (INACTIVE = on roster,
        // not yet in the playing rotation), so the active-roster cap applies.
        long active = playerTeamRepo.findByTeamId(teamId).stream()
                .filter(pt -> pt.getLineupRole() != LineupRole.MINORS)
                .count();
        if (active >= MAX_ACTIVE_ROSTER) {
            throw new ResourceConflictException(
                    "Active roster is full (max " + MAX_ACTIVE_ROSTER + ")");
        }
        assign(playerId, teamId, TransactionType.SIGN);
    }

    @Override
    public List<PlayerTransaction> getPlayerHistory(String playerId) {
        if (!playerRepo.existsById(playerId)) {
            throw new ResourceNotFoundException();
        }
        return playerTeamHistRepo.findByPlayerIdOrderByTransactionDateDesc(playerId).stream()
                .map(entityMapper::histToTransaction)
                .collect(Collectors.toList());
    }

    @Override
    public Team setLineup(String teamId, LineupRequest request) {
        TeamEntity team = teamRepo.findById(teamId)
                .orElseThrow(ResourceNotFoundException::new);
        List<LineupEntry> entries = request == null ? null : request.getEntries();
        if (entries == null || entries.isEmpty()) {
            throw new ResourceBadRequestException("Lineup is empty");
        }

        // current assignments for this team, indexed by player
        Map<String, PlayerTeamEntity> current = playerTeamRepo.findByTeamId(teamId).stream()
                .collect(Collectors.toMap(PlayerTeamEntity::getPlayerId, pt -> pt));

        // Resulting role per roster player: start from current, override with the
        // request. Players omitted from the request keep their existing role, so the
        // size caps below reflect the full post-update roster, not just the request.
        Map<String, LineupRole> resultingRoles = new HashMap<>();
        current.forEach((pid, pt) -> resultingRoles.put(pid, pt.getLineupRole()));

        validateLineupEntries(entries, current, resultingRoles);
        validateRosterCaps(resultingRoles);

        // all valid — apply
        for (LineupEntry e : entries) {
            PlayerTeamEntity pt = current.get(e.getPlayerId());
            pt.setLineupRole(toEntityRole(e.getLineupRole()));
            pt.setRotationOrder(e.getRotationOrder());
            playerTeamRepo.save(pt);
        }
        return teamQueryService.toTeamWithRoster(team);
    }

    /** Validate every entry in request order, recording each requested role in resultingRoles. */
    private void validateLineupEntries(List<LineupEntry> entries,
                                       Map<String, PlayerTeamEntity> current,
                                       Map<String, LineupRole> resultingRoles) {
        Set<String> seen = new HashSet<>();
        Set<Integer> rotationOrders = new HashSet<>();
        int starters = 0;
        for (LineupEntry e : entries) {
            LineupRole role = validateLineupEntry(e, current, seen);
            resultingRoles.put(e.getPlayerId(), role);
            if (role == LineupRole.STARTER) {
                starters++;
                // starters are an unordered set of 5 — they carry no rotation order
                if (e.getRotationOrder() != null) {
                    throw new ResourceBadRequestException("Starters must not have a rotation order");
                }
            }
            // rotationOrder is the bench substitution queue; when present it must be
            // unique across the whole lineup (first off the bench = 1, then 2, 3…).
            if (e.getRotationOrder() != null && !rotationOrders.add(e.getRotationOrder())) {
                throw new ResourceBadRequestException("Duplicate rotation order");
            }
        }
        if (starters != 5) {
            throw new ResourceBadRequestException("Lineup must have exactly 5 starters");
        }
    }

    private LineupRole validateLineupEntry(LineupEntry e, Map<String, PlayerTeamEntity> current,
                                           Set<String> seen) {
        String playerId = e.getPlayerId();
        if (playerId == null || !seen.add(playerId)) {
            throw new ResourceBadRequestException("Duplicate or missing player in lineup");
        }
        if (!current.containsKey(playerId)) {
            throw new ResourceNotFoundException(); // player not on this team
        }
        if (e.getLineupRole() == null) {
            throw new ResourceBadRequestException("Missing lineup role");
        }
        return toEntityRole(e.getLineupRole());
    }

    // Size caps over the resulting roster — also enforced here so role shuffles
    // can't grow the active roster past what the sign endpoint allows.
    private void validateRosterCaps(Map<String, LineupRole> resultingRoles) {
        long minors = resultingRoles.values().stream()
                .filter(r -> r == LineupRole.MINORS)
                .count();
        long active = resultingRoles.size() - minors;
        if (active > MAX_ACTIVE_ROSTER) {
            throw new ResourceBadRequestException(
                    "Active roster exceeds max " + MAX_ACTIVE_ROSTER);
        }
        if (minors > MAX_MINORS) {
            throw new ResourceBadRequestException(
                    "Minors exceeds max " + MAX_MINORS);
        }
    }

    @Override
    public void removePlayerFromTeam(String teamId, String playerId) {
        PlayerTeamEntity assignment = playerTeamRepo.findById(playerId)
                .filter(pt -> pt.getTeamId().equals(teamId))
                .orElseThrow(ResourceNotFoundException::new);
        playerTeamRepo.delete(assignment);

        PlayerTeamHistEntity hist = new PlayerTeamHistEntity();
        hist.setId(UUID.randomUUID().toString());
        hist.setPlayerId(playerId);
        hist.setTeamId(teamId);
        hist.setTransactionType(TransactionType.RELEASE);
        hist.setTransactionDate(LocalDateTime.now());
        playerTeamHistRepo.save(hist);
    }

    @Override
    public GameResult simulateGame(String homeTeamId, String awayTeamId, Long seed) {
        // Well-formed but a same-team matchup violates a business rule → 422 (#024 F).
        // Both team ids are validated by the engine, which throws ResourceNotFound
        // (→ 404) on an unknown id (#021 E) — no pre-check needed here.
        if (Objects.equals(homeTeamId, awayTeamId)) {
            throw new ResourceUnprocessableException();
        }
        // Optional in, random default (#024 B / #021 A) — persisted by the engine.
        long resolvedSeed = seed != null ? seed : seedSource.nextLong();
        SimResult sim = gameSimulator.simulate(homeTeamId, awayTeamId, resolvedSeed,
                simConfig.defaultPossessionsPerPeriod());
        // The engine returns only the score summary (no box score), so read the
        // persisted rows back into the shared GameResult shape.
        return getGame(sim.getGameId());
    }

    @Override
    public GameResult getGame(String gameId) {
        GameEntity game = gameRepo.findById(gameId)
                .orElseThrow(ResourceNotFoundException::new);
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(gameId);
        GameResult result = entityMapper.toGameResult(game, boxScores);
        result.setHomeTeamStats(StatsMath.teamGameStats(game, boxScores, true));
        result.setAwayTeamStats(StatsMath.teamGameStats(game, boxScores, false));
        return result;
    }

    @Override
    public List<GameEvent> getPlayByPlay(String gameId) {
        if (!gameRepo.existsById(gameId)) {
            throw new ResourceNotFoundException();
        }
        return gameEventRepo.findByGameIdOrderBySequenceAsc(gameId).stream()
                .map(entityMapper::entityToGameEvent)
                .collect(Collectors.toList());
    }

    /** Convert the generated API LineupRole model enum to the entity enum. */
    private LineupRole toEntityRole(
            software.daveturner.gametime.model.LineupRole role) {
        return LineupRole.valueOf(role.getValue());
    }

    /** Set the current assignment and append a history row. */
    private void assign(String playerId, String teamId, TransactionType type) {
        LocalDateTime now = LocalDateTime.now();

        PlayerTeamEntity current = new PlayerTeamEntity();
        current.setPlayerId(playerId);
        current.setTeamId(teamId);
        current.setTransactionType(type);
        current.setAssignedDate(now);
        // Default bucket: on the active roster, not yet slotted into the lineup.
        // Set the lineup PUT to promote into STARTER/ROTATION/BENCH or demote to MINORS.
        current.setLineupRole(LineupRole.INACTIVE);
        playerTeamRepo.save(current);

        PlayerTeamHistEntity hist = new PlayerTeamHistEntity();
        hist.setId(UUID.randomUUID().toString());
        hist.setPlayerId(playerId);
        hist.setTeamId(teamId);
        hist.setTransactionType(type);
        hist.setTransactionDate(now);
        playerTeamHistRepo.save(hist);
    }

    private Player toPlayerWithTeam(PlayerEntity entity) {
        Player player = entityMapper.mapEntityToPlayer(entity);
        playerTeamRepo.findById(entity.getId())
                .ifPresent(pt -> player.setCurrentTeamId(pt.getTeamId()));
        return player;
    }

}
