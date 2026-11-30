package software.daveturner.gametime.repo;

import java.util.List;
import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.PlayerTeamHistEntity;

public interface PlayerTeamHistRepo extends CrudRepository<PlayerTeamHistEntity, String> {
  List<PlayerTeamHistEntity> findByPlayerIdOrderByTransactionDateDesc(String playerId);
}
