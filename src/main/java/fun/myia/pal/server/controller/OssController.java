package fun.myia.pal.server.controller;

import com.aliyun.oss.OSS;
import com.aliyun.oss.common.utils.BinaryUtil;
import com.aliyun.oss.model.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/oss")
@Tag(name = "OSS API", description = "阿里云 OSS 相关接口")
@RequiredArgsConstructor
public class OssController {

    private static final Logger logger = LoggerFactory.getLogger(OssController.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String[] SUPPORTED_AUDIO_FORMATS = {"mp3", "wav", "aac", "flac", "m4a"};

    private final OSS ossClient; // 注入单例的OSS客户端

    @Value("${aliyun.oss.endpoint}")
    private String endpoint;

    @Value("${aliyun.oss.bucket}")
    private String bucket;

    @Value("${aliyun.oss.access-key-id}")
    private String accessKeyId;

    @Value("${aliyun.oss.access-key-secret}")
    private String accessKeySecret;

    @GetMapping("/token")
    @Operation(summary = "获取 OSS 上传 Token", description = "获取阿里云 OSS 临时上传凭证")
    public Map<String, String> getOssToken(
            @Parameter(description = "文件类型：avatar(头像,5MB限制) 或 storybook(绘本,20MB限制)，默认为avatar")
            @RequestParam(value = "type", defaultValue = "avatar") String type) {
        
        // 根据文件类型设置不同的目录和大小限制
        String dir;
        long maxSize;
        
        if ("storybook".equals(type)) {
            dir = "storybook/" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            maxSize = 50 * 1024 * 1024; // 50MB for storybook
        } else {
            dir = "avatar/" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            maxSize = 5 * 1024 * 1024; // 5MB for avatar
        }
        
        // 使用注入的单例OSS客户端
        long expireTime = 30;
        long expireEndTime = System.currentTimeMillis() + expireTime * 1000;
        Date expiration = new Date(expireEndTime);
        
        // 创建PolicyConditions对象，设置上传文件的大小限制、文件名前缀等。
        PolicyConditions policyConds = new PolicyConditions();
        // 设置上传文件的大小限制
        policyConds.addConditionItem(PolicyConditions.COND_CONTENT_LENGTH_RANGE, 0, maxSize);
        // 设置上传文件的前缀
        policyConds.addConditionItem(MatchMode.StartWith, PolicyConditions.COND_KEY, dir);

        // 生成签名
        String postPolicy = ossClient.generatePostPolicy(expiration, policyConds);
        byte[] binaryData = postPolicy.getBytes(StandardCharsets.UTF_8);
        String encodedPolicy = BinaryUtil.toBase64String(binaryData);
        String postSignature = ossClient.calculatePostSignature(postPolicy);

        // 返回结果
        Map<String, String> respMap = new LinkedHashMap<>();
        // 访问身份验证中用到的AccessKeyId
        respMap.put("accessId", accessKeyId);
        // Policy为经过Base64编码的字符串
        respMap.put("policy", encodedPolicy);
        // 签名字符串
        respMap.put("signature", postSignature);
        // 文件上传目录
        respMap.put("dir", dir);
        // 文件上传域名
        respMap.put("host", "https://" + bucket + "." + endpoint);
        // 设置上传到OSS文件的前缀
        respMap.put("expire", String.valueOf(expireEndTime / 1000));
        
        return respMap;
    }

    @GetMapping("/audio/info")
    @Operation(summary = "获取音频信息", description = "获取指定音频文件的信息，包括时长等")
    public ResponseEntity<?> getAudioInfo(
            @Parameter(description = "OSS对象键名，必须是支持的音频格式：mp3, wav, aac, flac, m4a") 
            @RequestParam String objectKey) throws Exception {
        
        // 验证输入参数
        if (!StringUtils.hasText(objectKey)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Object key cannot be empty"));
        }
        
        // 验证文件格式
        String fileExtension = getFileExtension(objectKey).toLowerCase();
        if (!isSupportedAudioFormat(fileExtension)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Unsupported audio format: " + fileExtension));
        }

        // 使用注入的单例OSS客户端
        // 检查文件是否存在
        if (!ossClient.doesObjectExist(bucket, objectKey)) {
            return ResponseEntity.notFound().build();
        }

        // 构建处理参数
        ProcessObjectRequest request = new ProcessObjectRequest(bucket, objectKey, "audio/info");
        
        // 处理音频
        GenericResult processResult = ossClient.processObject(request);
        
        // 读取处理结果
        OSSObject ossObject = ossClient.getObject(bucket, objectKey);
        String result = readOssObject(ossObject);
        
        // 解析JSON响应
        JsonNode jsonNode = objectMapper.readTree(result);
        
        // 检查是否包含必要的音频信息
        if (!jsonNode.has("Duration") || !jsonNode.has("AudioStreams")) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid audio file or processing failed"));
        }

        return ResponseEntity.ok(Map.of(
            "duration", jsonNode.path("Duration").asDouble(),
            "format", jsonNode.path("FormatName").asText(),
            "bitrate", jsonNode.path("Bitrate").asInt(),
            "channels", jsonNode.path("AudioStreams").get(0).path("Channels").asInt(),
            "sampleRate", jsonNode.path("AudioStreams").get(0).path("SampleRate").asText()
        ));
    }

    @GetMapping("/audio/total-duration")
    @Operation(summary = "获取音频总时长", description = "获取指定目录下所有音频文件的总时长")
    public ResponseEntity<?> getAudioTotalDuration(
            @Parameter(description = "OSS目录前缀，用于筛选要处理的音频文件") 
            @RequestParam String prefix) throws Exception {
        
        if (!StringUtils.hasText(prefix)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Prefix cannot be empty"));
        }

        // 使用注入的单例OSS客户端
        ListObjectsV2Request listRequest = new ListObjectsV2Request(bucket);
        listRequest.setPrefix(prefix);
        double totalDuration = 0.0;
        int totalFiles = 0;
        int errorFiles = 0;
        Map<String, String> errors = new LinkedHashMap<>();

        ListObjectsV2Result result;
        do {
            result = ossClient.listObjectsV2(listRequest);
            for (OSSObjectSummary objectSummary : result.getObjectSummaries()) {
                String key = objectSummary.getKey();
                // 跳过目录和非支持的音频格式
                if (key.endsWith("/") || !isSupportedAudioFormat(getFileExtension(key))) {
                    continue;
                }
                
                try {
                    // 获取音频文件信息
                    ProcessObjectRequest request = new ProcessObjectRequest(bucket, key, "audio/info");
                    GenericResult processResult = ossClient.processObject(request);
                    
                    // 读取处理结果
                    OSSObject ossObject = ossClient.getObject(bucket, key);
                    String audioInfo = readOssObject(ossObject);

                    // 解析JSON并累加时长
                    JsonNode jsonNode = objectMapper.readTree(audioInfo);
                    if (jsonNode.has("Duration")) {
                        totalDuration += jsonNode.path("Duration").asDouble();
                        totalFiles++;
                    } else {
                        errorFiles++;
                        errors.put(key, "No duration information");
                    }
                } catch (Exception e) {
                    errorFiles++;
                    errors.put(key, e.getMessage());
                }
            }
            listRequest.setContinuationToken(result.getNextContinuationToken());
        } while (result.isTruncated());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("totalDuration", totalDuration);
        response.put("totalFiles", totalFiles);
        response.put("errorFiles", errorFiles);
        if (!errors.isEmpty()) {
            response.put("errors", errors);
        }

        return ResponseEntity.ok(response);
    }

    private String readOssObject(OSSObject ossObject) throws IOException {
        try (InputStream inputStream = ossObject.getObjectContent();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }
            return outputStream.toString(StandardCharsets.UTF_8.name());
        }
    }

    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        return lastDotIndex > 0 ? filename.substring(lastDotIndex + 1) : "";
    }

    private boolean isSupportedAudioFormat(String extension) {
        for (String format : SUPPORTED_AUDIO_FORMATS) {
            if (format.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 上传字节数组到OSS
     * @param bytes 要上传的字节数组
     * @param fileName OSS中的文件名
     * @return 文件的OSS URL
     */
    public String uploadBytes(byte[] bytes, String fileName) throws IOException {
        try {
            ossClient.putObject(bucket, fileName, new ByteArrayInputStream(bytes));
            return generateUrl(fileName);
        } catch (Exception e) {
            logger.error("Failed to upload bytes to OSS", e);
            throw new IOException("Failed to upload to OSS: " + e.getMessage());
        }
    }

    /**
     * 生成文件的OSS URL
     * @param fileName OSS中的文件名
     * @return 文件的OSS URL
     */
    private String generateUrl(String fileName) {
        // 设置URL过期时间为1年
        Date expiration = new Date(System.currentTimeMillis() + 365L * 24 * 60 * 60 * 1000);
        URL url = ossClient.generatePresignedUrl(bucket, fileName, expiration);
        return url.toString();
    }
} 