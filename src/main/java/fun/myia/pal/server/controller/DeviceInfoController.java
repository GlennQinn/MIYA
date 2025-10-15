package fun.myia.pal.server.controller;

import fun.myia.pal.server.service.DeviceInfoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/device-info")
@Tag(name = "DeviceInfo API", description = "操作 Device 信息的接口")
public class DeviceInfoController {

    private final DeviceInfoService deviceInfoService;

    @Autowired
    public DeviceInfoController(DeviceInfoService deviceInfoService) {
        this.deviceInfoService = deviceInfoService;
    }

    @PostMapping("/bind")
    public ResponseEntity<?> bindDeviceWithChild(@RequestBody BindDeviceRequest request) {
        deviceInfoService.bindDeviceWithChild(request.getAuthCode(), request.getChildInfoId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/unbind/{deviceId}")
    public ResponseEntity<?> unbindDevice(@PathVariable String deviceId) {
        deviceInfoService.unbindDeviceByDeviceId(deviceId);
        return ResponseEntity.ok().build();
    }

    @Data
    public static class BindDeviceRequest {
        private String authCode;
        private Long childInfoId;
    }
}
