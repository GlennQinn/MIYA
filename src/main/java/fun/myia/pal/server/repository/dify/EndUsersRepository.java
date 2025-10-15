package fun.myia.pal.server.repository.dify;

import fun.myia.pal.server.entity.dify.EndUsers;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RepositoryRestResource(path = "end_users", collectionResourceRel = "end-users")
public interface EndUsersRepository extends PagingAndSortingRepository<EndUsers, UUID>, CrudRepository<EndUsers, UUID> {

    List<EndUsers> findAllBySessionIdAndAppId(String sessionId, UUID appId,Pageable pageable);

}
