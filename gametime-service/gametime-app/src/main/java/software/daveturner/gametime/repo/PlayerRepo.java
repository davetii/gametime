package software.daveturner.gametime.repo;

import java.util.Collection;
import java.util.List;
import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.PlayerEntity;

public interface PlayerRepo extends CrudRepository<PlayerEntity, String> {
  List<PlayerEntity> findByIdIn(Collection<String> ids);
}
