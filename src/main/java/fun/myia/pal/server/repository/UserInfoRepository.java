package fun.myia.pal.server.repository;


import fun.myia.pal.server.entity.WxUserInfo;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.Optional;

@RepositoryRestResource(path = "user-info", collectionResourceRel = "user-info")
public interface UserInfoRepository extends PagingAndSortingRepository<WxUserInfo, Long>, CrudRepository<WxUserInfo, Long> {

    // 根据 wechatId 查询用户
    Optional<WxUserInfo> findByWechatId(String wechatId);

}
