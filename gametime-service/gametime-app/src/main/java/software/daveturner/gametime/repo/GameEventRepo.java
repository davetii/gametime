package software.daveturner.gametime.repo;

import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.GameEventEntity;

import java.util.List;

public interface GameEventRepo extends CrudRepository<GameEventEntity, String> {

    /** Play-by-play for a game in event order (sequence is game-wide — #020). */
    List<GameEventEntity> findByGameIdOrderBySequenceAsc(String gameId);
}
