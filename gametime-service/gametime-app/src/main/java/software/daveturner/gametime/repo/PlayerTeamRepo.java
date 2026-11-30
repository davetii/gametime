package software.daveturner.gametime.repo;

import java.util.List;
import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.PlayerTeamEntity;

public interface PlayerTeamRepo extends CrudRepository<PlayerTeamEntity, String> {
  List<PlayerTeamEntity> findByTeamId(String teamId);
}
