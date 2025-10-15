package fun.myia.pal.server.repository;


import fun.myia.pal.server.entity.OperationLog;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;


@RepositoryRestResource(collectionResourceRel = "operation_log", path = "operation-log")
public interface OperationLogRepository extends PagingAndSortingRepository<OperationLog, Long>, CrudRepository<OperationLog, Long> {
}

