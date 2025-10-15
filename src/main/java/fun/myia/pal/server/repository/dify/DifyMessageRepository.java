package fun.myia.pal.server.repository.dify;

import fun.myia.pal.server.entity.dify.DifyMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RepositoryRestResource(path = "messages", collectionResourceRel = "messages")
public interface DifyMessageRepository extends PagingAndSortingRepository<DifyMessage, UUID>, CrudRepository<DifyMessage, UUID> {

    @Query("SELECT m FROM DifyMessage m WHERE m.appId =:appId and  m.fromEndUserId IN :userIds")
    List<DifyMessage> findAllByFromEndUserIdList(@Param("userIds") List<UUID> fromEndUserIdList,@Param("appId") UUID appId, Pageable pageable);

    @Query("SELECT m FROM DifyMessage m WHERE m.appId = :appId AND m.fromEndUserId IN :userIds AND DATE(m.createdAt) = :date")
    List<DifyMessage> findAllByFromEndUserIdListAndDate(@Param("userIds") List<UUID> fromEndUserIdList, @Param("appId") UUID appId, @Param("date") LocalDate date, Pageable pageable);

    @Query("SELECT m FROM DifyMessage m WHERE m.appId = :appId AND m.fromEndUserId IN :userIds AND DATE(m.createdAt) >= :startDate AND DATE(m.createdAt) <= :endDate ORDER BY m.createdAt DESC")
    List<DifyMessage> findAllByFromEndUserIdListAndDateRange(@Param("userIds") List<UUID> fromEndUserIdList, @Param("appId") UUID appId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, Pageable pageable);

    @Query("SELECT COUNT(m) FROM DifyMessage m WHERE m.appId = :appId AND m.fromEndUserId IN :userIds")
    Long countByFromEndUserIdList(@Param("userIds") List<UUID> fromEndUserIdList, @Param("appId") UUID appId);

    @Query("SELECT m FROM DifyMessage m WHERE m.appId = :appId AND m.fromEndUserId IN :userIds AND m.createdAt >= :afterTime ORDER BY m.createdAt DESC")
    List<DifyMessage> findAllByFromEndUserIdListAfterTime(@Param("userIds") List<UUID> fromEndUserIdList, @Param("appId") UUID appId, @Param("afterTime") LocalDateTime afterTime, Pageable pageable);
}
