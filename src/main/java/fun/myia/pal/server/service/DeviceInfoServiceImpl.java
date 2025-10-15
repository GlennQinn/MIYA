package fun.myia.pal.server.service;

import fun.myia.pal.server.repository.DeviceInfoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.redisson.api.RedissonClient;
import fun.myia.pal.server.entity.DeviceInfo;
import fun.myia.pal.server.dto.DeviceUnBindDTO;
import java.util.Optional;

@Service
@Slf4j
public class DeviceInfoServiceImpl implements DeviceInfoService {

    private final DeviceInfoRepository deviceInfoRepository;
    private final XiaozhiManager xiaozhiManager;
    private final RedissonClient redissonClient;

    @Autowired
    public DeviceInfoServiceImpl(DeviceInfoRepository deviceInfoRepository, 
                                XiaozhiManager xiaozhiManager, 
                                RedissonClient redissonClient) {
        this.deviceInfoRepository = deviceInfoRepository;
        this.xiaozhiManager = xiaozhiManager;
        this.redissonClient = redissonClient;
    }

    @Override
    public void bindDeviceWithChild(String authCode, Long ChildId) {
        // 1. 从redis获取deviceId，使用Redisson
        String deviceKey = "ota:activation:code:" + authCode;
        String deviceId = null;
        
        try {
            // 使用Redisson的RBucket来获取值
            deviceId = (String) redissonClient.getBucket(deviceKey).get();
            log.debug("从Redis获取设备ID - authCode: {}, deviceId: {}", authCode, deviceId);
        } catch (Exception e) {
            log.error("从Redis获取设备ID失败 - authCode: {}, error: {}", authCode, e.getMessage(), e);
            throw new RuntimeException("Redis读取失败: " + e.getMessage(), e);
        }
        
        if (deviceId == null) {
            log.warn("激活码无效或已过期 - authCode: {}", authCode);
            throw new RuntimeException("激活码错误或已过期");
        }

        // 2. 设备实际绑定
        try {
            xiaozhiManager.bindDevice(authCode);
            log.info("设备绑定成功 - deviceId: {}, authCode: {}, childId: {}", deviceId, authCode, ChildId);
        } catch (Exception e) {
            log.error("设备绑定失败 - deviceId: {}, childId: {}, error: {}", deviceId, ChildId, e.getMessage(), e);
            throw new RuntimeException("设备绑定失败: " + e.getMessage(), e);
        }

        // 3. 创建DeviceInfo并保存
        try {
            DeviceInfo deviceInfo = DeviceInfo.builder()
                    .deviceId(deviceId)
                    .childId(ChildId)
                    .build();
            deviceInfoRepository.save(deviceInfo);
            log.info("设备信息保存成功 - deviceId: {}, childId: {}", deviceId, ChildId);
            
            // 绑定成功后，可以选择删除Redis中的激活码
            try {
                boolean deleted = redissonClient.getBucket(deviceKey).delete();
                log.debug("删除激活码缓存 - authCode: {}, deleted: {}", authCode, deleted);
            } catch (Exception e) {
                log.warn("删除激活码缓存失败 - authCode: {}, error: {}", authCode, e.getMessage());
                // 删除缓存失败不影响主业务流程
            }
        } catch (Exception e) {
            log.error("保存设备信息失败 - deviceId: {}, childId: {}, error: {}", deviceId, ChildId, e.getMessage(), e);
            throw new RuntimeException("保存设备信息失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void unbindDeviceByDeviceId(String deviceId) {
        if (deviceId == null || deviceId.isEmpty()) {
            log.error("设备ID为空");
            throw new IllegalArgumentException("设备ID不能为空");
        }
        
        try {
            Optional<DeviceInfo> deviceInfoOpt = deviceInfoRepository.findDeviceInfoByDeviceId(deviceId);
            if (deviceInfoOpt.isPresent()) {
                DeviceInfo deviceInfo = deviceInfoOpt.get();
                log.info("开始解绑设备 - deviceId: {}, childId: {}", deviceId, deviceInfo.getChildId());
                
                // 调用小智管理器解绑设备
                DeviceUnBindDTO dto = new DeviceUnBindDTO();
                dto.setDeviceId(deviceId);
                xiaozhiManager.unbindDevice(dto);
                
                // 删除数据库中的设备信息
                deviceInfoRepository.delete(deviceInfo);
                log.info("设备解绑成功 - deviceId: {}", deviceId);
            } else {
                log.warn("设备信息不存在 - deviceId: {}", deviceId);
            }
        } catch (Exception e) {
            log.error("设备解绑失败 - deviceId: {}, error: {}", deviceId, e.getMessage(), e);
            throw new RuntimeException("设备解绑失败: " + e.getMessage(), e);
        }
    }
}
