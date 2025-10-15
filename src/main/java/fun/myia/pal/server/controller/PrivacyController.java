package fun.myia.pal.server.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * 隐私协议控制器
 * 提供隐私协议的获取和版本管理功能
 */
@RestController
@RequestMapping("/privacy")
public class PrivacyController {

    @Value("${privacy.version:2025.7.21}")
    private String privacyVersion;

    @Value("${privacy.effective-date:2025-07-21}")
    private String effectiveDate;

    @Value("${privacy.last-update:2025-07-21}")
    private String lastUpdate;

    @Value("${privacy.content:}")
    private String privacyContent;

    public PrivacyController() {
    }

    /**
     * 获取最新隐私协议
     * @return 隐私协议信息，包含版本号和内容
     */
    @GetMapping("/latest")
    public ResponseEntity<Map<String, Object>> getLatestPrivacy() {
            Map<String, Object> response = new HashMap<>();
            response.put("version", privacyVersion);
            response.put("effectiveDate", effectiveDate);
            response.put("lastUpdate", lastUpdate);
            response.put("content", getPrivacyContent());
            response.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            
            return ResponseEntity.ok(response);
    }

    /**
     * 获取隐私协议版本信息
     * @return 版本信息
     */
    @GetMapping("/version")
    public ResponseEntity<Map<String, Object>> getPrivacyVersion() {
        Map<String, Object> response = new HashMap<>();
        response.put("version", privacyVersion);
        response.put("effectiveDate", effectiveDate);
        response.put("lastUpdate", lastUpdate);
        response.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        
        return ResponseEntity.ok(response);
    }

    /**
     * 检查隐私协议版本
     * @param version 客户端版本号
     * @return 是否需要更新
     */
    @GetMapping("/check")
    public ResponseEntity<Map<String, Object>> checkPrivacyVersion(@RequestParam String version) {
        Map<String, Object> response = new HashMap<>();
        boolean needsUpdate = !privacyVersion.equals(version);
        
        response.put("needsUpdate", needsUpdate);
        response.put("currentVersion", privacyVersion);
        response.put("clientVersion", version);
        response.put("effectiveDate", effectiveDate);
        response.put("lastUpdate", lastUpdate);
        
        return ResponseEntity.ok(response);
    }

    /**
     * 获取隐私协议内容
     * @return 隐私协议文本内容
     */
    private String getPrivacyContent() {
        // 直接从配置文件获取隐私协议内容
        if (privacyContent != null && !privacyContent.trim().isEmpty()) {
            return privacyContent;
        }
        
        // 如果配置文件中没有内容，返回空字符串
        return "";
    }
} 