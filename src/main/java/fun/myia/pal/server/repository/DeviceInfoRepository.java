package fun.myia.pal.server.repository;

import fun.myia.pal.server.entity.DeviceInfo;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.Optional;

@RepositoryRestResource(path = "device-info", collectionResourceRel = "device-info")
public interface DeviceInfoRepository extends PagingAndSortingRepository<DeviceInfo, Long>, CrudRepository<DeviceInfo, Long> {
    Optional<DeviceInfo> findDeviceInfoByDeviceId(String deviceId);

    Optional<DeviceInfo> findDeviceInfoByChildId(Long childId);
}
