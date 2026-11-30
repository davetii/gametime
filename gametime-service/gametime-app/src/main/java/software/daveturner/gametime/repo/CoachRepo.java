package software.daveturner.gametime.repo;

import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.CoachEntity;

public interface CoachRepo extends CrudRepository<CoachEntity, Long> {
}
