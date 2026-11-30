package software.daveturner.gametime.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * A single game: the matchup and its outcome. References home/away team only —
 * there is no season/schedule table yet (Phase 5), so no season FK
 * (decisions.md #020). The engine that fills this lands in §3.2+.
 */
@Entity
@Table(name = "game", schema = "gametime")
@Data
public class GameEntity {

    @Id
    private String id;

    @Column(name = "home_team_id", nullable = false)
    private String homeTeamId;

    @Column(name = "away_team_id", nullable = false)
    private String awayTeamId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private GameStatus status;

    @Column(name = "home_score")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer homeScore;

    @Column(name = "away_score")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer awayScore;

    @Column(name = "periods")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer periods;

    /**
     * §3.6 (#024 B): the RNG seed this game was simulated with, persisted so the
     * game is reproducible from its own record. Set by {@link
     * software.daveturner.gametime.sim.GameSimulator} at persist time.
     */
    @Column(name = "seed")
    private Long seed;

    @Column(name = "home_possessions")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer homePossessions;

    @Column(name = "away_possessions")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer awayPossessions;

    /** Game-world time (#045 G); never use create_date. */
    @Column(name = "played_at")
    private LocalDateTime playedAt;

}
