package software.daveturner.gametime.repo;

import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.PlayerEntity;

import java.util.Collection;
import java.util.List;

public interface PlayerRepo extends CrudRepository<PlayerEntity, String> {
    List<PlayerEntity> findByIdIn(Collection<String> ids);
}
