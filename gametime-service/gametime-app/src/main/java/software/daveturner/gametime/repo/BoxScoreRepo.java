package software.daveturner.gametime.repo;

import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.BoxScoreEntity;

import java.util.List;

public interface BoxScoreRepo extends CrudRepository<BoxScoreEntity, String> {

    /** All per-player stat lines for a single game. */
    List<BoxScoreEntity> findByGameId(String gameId);
}
