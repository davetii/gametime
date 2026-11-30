package software.daveturner.gametime.repo;

import org.springframework.data.repository.CrudRepository;
import software.daveturner.gametime.entity.GmEntity;

public interface GmRepo extends CrudRepository<GmEntity, Long> {}
