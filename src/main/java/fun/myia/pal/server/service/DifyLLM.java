package fun.myia.pal.server.service;

import io.github.imfangs.dify.client.*;
import io.github.imfangs.dify.client.enums.FileTransferMethod;
import io.github.imfangs.dify.client.enums.FileType;
import io.github.imfangs.dify.client.enums.ResponseMode;
import io.github.imfangs.dify.client.model.DifyConfig;
import io.github.imfangs.dify.client.model.chat.ChatMessage;
import io.github.imfangs.dify.client.model.chat.ChatMessageResponse;
import io.github.imfangs.dify.client.model.file.FileInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.checkerframework.checker.i18n.qual.LocalizableKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.*;

/**
 * Dify AI 大语言模型服务类
 * 
 * 主要功能：
 * 1. 管理与Dify AI平台的连接和通信
 * 2. 提供带上下文和无上下文的对话服务
 * 3. 支持多种API密钥的客户端缓存管理
 * 4. 处理图片和文本的混合输入
 */
@Slf4j
@Service()
public class DifyLLM {
    @Value("${custom.llm.dify.baseUrl:https://api.dify.ai/v1}")
    String baseUrl;
    @Autowired
    RedisTemplate<String, String> redisTemplate;
    @Autowired
    private PdfToImageService pdfToImageService;

    /**
     * 客户端缓存池
     * 为不同的API密钥创建和缓存DifyClient实例，避免重复创建
     */
    private final ConcurrentHashMap<String, DifyClient> clientCache = new ConcurrentHashMap<>();

    /**
     * 获取或创建Dify客户端实例
     * 使用缓存机制，相同API密钥复用同一个客户端
     * 
     * @param apiKey Dify API密钥
     * @return 配置好的DifyClient实例
     */
    private DifyClient getOrCreateClient(String apiKey) {
        return clientCache.computeIfAbsent(apiKey, key -> {
            DifyConfig config = DifyConfig.builder()
                .baseUrl(baseUrl)
                .apiKey(key)
                .connectTimeout(5000)    // 连接超时5秒
                .readTimeout(60000)      // 读取超时60秒
                .writeTimeout(30000)     // 写入超时30秒
                .build();
            return DifyClientFactory.createClient(config);
        });
    }

    /**
     * 根据文件URL推断文件类型
     * 
     * @param url 文件URL
     * @return 推断的文件类型
     */
    private FileType determineFileType(String url) {
        if (url == null || url.trim().isEmpty()) {
            return FileType.IMAGE; // 默认为图片类型
        }
        
        String lowerUrl = url.toLowerCase();
        
        // 检查是否为PDF文档
        if (lowerUrl.contains(".pdf")) {
            log.debug("检测到PDF文件: {}", url);
            return FileType.DOCUMENT;
        }
        
        // 检查是否为图片格式
        if (lowerUrl.contains(".jpg") || lowerUrl.contains(".jpeg") || 
            lowerUrl.contains(".png") || lowerUrl.contains(".gif") || 
            lowerUrl.contains(".bmp") || lowerUrl.contains(".webp") ||
            lowerUrl.contains(".svg") || lowerUrl.contains(".tiff")) {
            log.debug("检测到图片文件: {}", url);
            return FileType.IMAGE;
        }
        
        // 检查其他文档格式
        if (lowerUrl.contains(".doc") || lowerUrl.contains(".docx") || 
            lowerUrl.contains(".txt") || lowerUrl.contains(".rtf")) {
            log.debug("检测到文档文件: {}", url);
            return FileType.DOCUMENT;
        }
        
        // 默认返回图片类型
        log.debug("无法确定文件类型，默认为图片: {}", url);
        return FileType.IMAGE;
    }

    /**
     * 处理文件URL，如果是PDF则转换为图片
     * @param url 原始文件URL
     * @return 处理后的URL（如果是PDF则返回转换后的图片URL）
     */
    private String processFileUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return url;
        }

        if (url.toLowerCase().endsWith(".pdf")) {
            try {
                String imageUrl = pdfToImageService.convertPdfToLongImage(url);
                log.info("PDF文件已转换为图片: {} -> {}", url, imageUrl);
                return imageUrl;
            } catch (Exception e) {
                log.error("PDF转换图片失败: {}", url, e);
                return url; // 转换失败时返回原始URL
            }
        }
        return url;
    }

    /**
     * 处理文件URL列表，转换所有PDF为图片
     * @param urls 原始文件URL列表
     * @return 处理后的URL列表
     */
    private List<String> processFileUrls(List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return new ArrayList<>();
        }

        List<String> processedUrls = new ArrayList<>();
        for (String url : urls) {
            processedUrls.add(processFileUrl(url));
        }
        return processedUrls;
    }

    /**
     * 带对话上下文的聊天方法
     * 
     * 功能特点：
     * - 维护对话上下文，支持多轮对话
     * - 使用Redis存储会话ID，保持对话连续性
     * - 支持图片输入处理
     * - 主要用于与用户的日常对话交互
     * 
     * @param query 用户输入的问题或消息
     * @param userID 用户ID，用于区分不同用户的对话
     * @param urls 图片URL列表，可为空
     * @param apiKey 使用的API密钥
     * @return AI的回复内容
     */
    public String chat(String query, String userID, List<String> urls, String apiKey) {
        DifyClient client = getOrCreateClient(apiKey);
        ArrayList<FileInfo> files = new ArrayList<>();

        // 处理所有文件URL，将PDF转换为图片
        List<String> processedUrls = processFileUrls(urls);
        
        for (String url : processedUrls) {
            FileType fileType = determineFileType(url);
            FileInfo file = FileInfo.builder()
                .type(fileType)
                .transferMethod(FileTransferMethod.REMOTE_URL)
                .url(url)
                .build();
            files.add(file);
            log.debug("添加文件到聊天: URL={}, 类型={}", url, fileType);
        }
        
        // 从Redis获取对话ID，维持对话上下文
        String redisKey = userID + "_ConversationId";
        String conversationId = redisTemplate.opsForValue().get(redisKey);

        ChatMessage message = ChatMessage.builder()
            .query(query)
            .files(files)
            .user(userID)
            .conversationId(conversationId)
            .responseMode(ResponseMode.BLOCKING)
            .build();

        String resp = "抱歉，服务有异常";
        try {
            ChatMessageResponse response = client.sendChatMessage(message);
            resp = response.getAnswer();
            log.info("用户:{} 发送消息: {}, 返回: {}", userID, query, resp);
            // 更新Redis中的对话ID，设置3分钟过期时间
            redisTemplate.opsForValue().set(redisKey, response.getConversationId(), 3, TimeUnit.MINUTES);
        } catch (IOException e) {
            log.error("Error sending chat message", e);
        }
        return resp;
    }

    /**
     * 无对话上下文的聊天方法
     * 
     * 功能特点：
     * - 每次调用都是独立的，不保持对话上下文
     * - 主要用于英语评级和档案生成等分析任务
     * - 不使用Redis存储会话信息
     * - 适合批量处理和一次性分析任务
     * 
     * 在英语评级系统中的应用：
     * 1. 英语评级分析：
     *    - 输入：孩子的所有聊天记录问题部分
     *    - 使用：rankApiKey
     *    - 输出：结构化的英语水平评级（词汇量、语法、发音等）
     * 
     * 2. 档案生成：
     *    - 输入：孩子的问答对历史记录
     *    - 使用：archiveApiKey  
     *    - 输出：综合的学习档案和建议
     * 
     * @param query 要分析的文本内容（聊天记录或问答对）
     * @param userID 用户ID（孩子ID）
     * @param urls 图片URL列表，通常为空
     * @param apiKey 专用的API密钥（rankApiKey或archiveApiKey）
     * @return AI分析结果
     */
    /**
     * 发送独立聊天请求到Dify服务（不关联对话上下文）
     * 
     * @param query 用户输入的查询内容
     * @param userID 用户唯一标识
     * @param urls 图片URL列表（可为空）
     * @param apiKey Dify API密钥
     * @return 返回Dify服务的响应内容，若出错返回默认错误信息
     */
    public String chatWithoutConversation(String query, String userID, List<String> urls, String apiKey) {
        DifyClient client = getOrCreateClient(apiKey);
        ArrayList<FileInfo> files = new ArrayList<>();

        // 处理所有文件URL，将PDF转换为图片
        List<String> processedUrls = processFileUrls(urls);
        
        for (String url : processedUrls) {
            FileType fileType = determineFileType(url);
            FileInfo file = FileInfo.builder()
                    .type(fileType)
                    .transferMethod(FileTransferMethod.REMOTE_URL)
                    .url(url)
                    .build();
            files.add(file);
            
            log.debug("添加文件到无上下文聊天: URL={}, 类型={}", url, fileType);
        }
        
        // 不使用对话ID，每次都是独立的分析请求
        String conversationId = "";

        ChatMessage message = ChatMessage.builder()
                .query(query)
                .files(files)
                .user(userID)
                .conversationId(conversationId)
                .responseMode(ResponseMode.BLOCKING)
                .build();

        String resp = "抱歉，服务有异常";
        try {
            ChatMessageResponse response = client.sendChatMessage(message);
            resp = response.getAnswer();
            log.info("用户:{} 无上下文聊天完成，查询长度: {}, 文件数量: {}, 响应长度: {}", 
                    userID, query != null ? query.length() : 0, files.size(), resp != null ? resp.length() : 0);
        } catch (IOException e) {
            log.error("Error sending chat message", e);
        }
        return resp;
    }
}
