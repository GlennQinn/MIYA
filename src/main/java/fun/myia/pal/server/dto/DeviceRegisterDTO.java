package fun.myia.pal.server.dto;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Setter
@Getter
public class DeviceRegisterDTO implements Serializable {
    private String macAddress;
}