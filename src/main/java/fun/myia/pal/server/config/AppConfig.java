package fun.myia.pal.server.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.UUID;

@Data
@Configuration
@ConfigurationProperties(prefix = "myia.app")
public class AppConfig {
    private List<UUID> defaultAppIds;
} 