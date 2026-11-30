package software.daveturner.gametime.repo;

import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.PlayerTeamHistEntity;

import java.util.List;

public interface PlayerTeamHistRepo extends CrudRepository<PlayerTeamHistEntity, String> {
    List<PlayerTeamHistEntity> findByPlayerIdOrderByTransactionDateDesc(String playerId);
}
