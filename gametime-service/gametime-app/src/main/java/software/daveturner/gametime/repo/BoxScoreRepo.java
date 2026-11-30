package software.daveturner.gametime.repo;

import java.util.List;
import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.BoxScoreEntity;

public interface BoxScoreRepo extends CrudRepository<BoxScoreEntity, String> {

  /** All per-player stat lines for a single game. */
  List<BoxScoreEntity> findByGameId(String gameId);
}
