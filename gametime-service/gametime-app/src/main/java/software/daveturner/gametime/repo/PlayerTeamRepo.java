package software.daveturner.gametime.repo;

import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.PlayerTeamEntity;

import java.util.List;

public interface PlayerTeamRepo extends CrudRepository<PlayerTeamEntity, String> {
    List<PlayerTeamEntity> findByTeamId(String teamId);
}
