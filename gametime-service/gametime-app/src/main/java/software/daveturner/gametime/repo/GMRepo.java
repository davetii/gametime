package software.daveturner.gametime.repo;

import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.GMEntity;

public interface GMRepo extends CrudRepository<GMEntity, Long> {
}
