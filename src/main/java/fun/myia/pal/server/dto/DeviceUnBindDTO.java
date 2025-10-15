package fun.myia.pal.server.dto;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Setter
@Getter
public class DeviceUnBindDTO implements Serializable {
    private String deviceId;
}