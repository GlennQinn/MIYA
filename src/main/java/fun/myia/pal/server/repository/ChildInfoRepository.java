package fun.myia.pal.server.repository;

import fun.myia.pal.server.entity.ChildInfo;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.List;

@RepositoryRestResource(path = "child-info", collectionResourceRel = "child-info")
public interface ChildInfoRepository extends PagingAndSortingRepository<ChildInfo, Long>, CrudRepository<ChildInfo, Long> {

    // 根据 parentId 查询所有孩子信息
    List<ChildInfo> findByParentId(Long parentId);
}
