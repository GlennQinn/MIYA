package fun.myia.pal.server.config;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PreDestroy;

/**
 * OSS配置类
 * 提供单例的OSS客户端Bean，线程安全，可在整个应用中复用
 */
@Configuration
@Slf4j
public class OssConfig {

    @Value("${aliyun.oss.endpoint}")
    private String endpoint;

    @Value("${aliyun.oss.bucket}")
    private String bucket;

    @Value("${aliyun.oss.access-key-id}")
    private String accessKeyId;

    @Value("${aliyun.oss.access-key-secret}")
    private String accessKeySecret;

    private OSS ossClient;

    /**
     * 创建OSS客户端Bean
     * OSS客户端是线程安全的，可以在整个应用生命周期中复用
     * 
     * @return OSS客户端实例
     */
    @Bean
    public OSS ossClient() {
        try {
            log.info("初始化OSS客户端，endpoint: {}, bucket: {}", endpoint, bucket);
            
            // 创建OSS客户端实例，使用传统方式
            ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
            
            log.info("OSS客户端初始化成功");
            return ossClient;
            
        } catch (Exception e) {
            log.error("OSS客户端初始化失败，endpoint: {}, 错误: {}", 
                     endpoint, e.getMessage(), e);
            throw new RuntimeException("OSS客户端初始化失败", e);
        }
    }

    /**
     * Bean销毁时关闭OSS客户端
     */
    @PreDestroy
    public void destroy() {
        if (ossClient != null) {
            try {
                ossClient.shutdown();
                log.info("OSS客户端已关闭");
            } catch (Exception e) {
                log.warn("关闭OSS客户端时发生异常: {}", e.getMessage());
            }
        }
    }
} 