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
 * Current roster assignment: at most one team per player (player_id is the PK).
 * A free agent simply has no row here.
 */
@Entity
@Table(name = "player_team", schema = "gametime")
@Data
public class PlayerTeamEntity {

    @Id
    @Column(name = "player_id")
    private String playerId;

    @Column(name = "team_id", nullable = false)
    private String teamId;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false)
    private TransactionType transactionType;

    @Column(name = "assigned_date")
    private LocalDateTime assignedDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "lineup_role")
    private LineupRole lineupRole;

    @Column(name = "rotation_order")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer rotationOrder;

}
