package software.daveturner.gametime.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "coach", schema = "gametime")
@Data
public class CoachEntity {

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    // Decision-making attributes (1-20, avg 10) read by the Phase 3 engine.
    // Modifiers on a baseline, not absolutes (decisions.md #018, coach.md).
    @Column(name = "pace")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer pace;

    @Column(name = "offensive_scheme")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer offensiveScheme;

    @Column(name = "defensive_scheme")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer defensiveScheme;

    @Column(name = "rotation_depth")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer rotationDepth;

    @Column(name = "substitution_aggressiveness")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer substitutionAggressiveness;

    @Column(name = "matchup_aggressiveness")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer matchupAggressiveness;

    @JsonBackReference
    @OneToOne(cascade = CascadeType.ALL, mappedBy = "coach")
    private TeamEntity team;

    public TeamEntity getTeam() {
        return team;
    }
    public void setTeam(TeamEntity team) {
        this.team = team;
    }

    @Id
    @Column(name = "id", nullable = false)
    private String id;
}
