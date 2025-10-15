package fun.myia.pal.server.service;

import fun.myia.pal.server.dto.DeviceRegisterDTO;
import fun.myia.pal.server.dto.DeviceUnBindDTO;

public interface XiaozhiManager {
    /**
     * 绑定设备
     */
    void bindDevice(String deviceCode);

    /**
     * 解绑设备
     */
    void unbindDevice(DeviceUnBindDTO unDeviveBind);
}
