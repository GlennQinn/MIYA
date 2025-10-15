package fun.myia.pal.server.service;

public interface DeviceInfoService {

    // 使用验证码激活设备，并建立设备和Child的关联关系
    void bindDeviceWithChild(String authCode, Long ChildId);

    // 解绑设备
    void unbindDeviceByDeviceId(String deviceId);
}
