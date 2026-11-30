package software.daveturner.gametime.repo;

import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.GameEntity;

public interface GameRepo extends CrudRepository<GameEntity, String> {
}
