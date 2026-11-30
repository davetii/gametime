package software.daveturner.gametime.repo;

import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.TeamEntity;

public interface TeamRepo extends CrudRepository<TeamEntity, String> {
}
