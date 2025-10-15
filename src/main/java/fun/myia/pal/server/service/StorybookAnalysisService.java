package fun.myia.pal.server.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fun.myia.pal.server.entity.Storybook;
import fun.myia.pal.server.repository.StorybookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Optional;

/**
 * 绘本AI识别异步服务
 * 
 * 主要功能：
 * 1. 异步调用Dify LLM进行绘本识别和解读
 * 2. 解析AI返回的结构化数据
 * 3. 更新绘本数据库记录
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StorybookAnalysisService {

    private final StorybookRepository storybookRepository;
    private final DifyLLM difyLLM;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * Dify AI 绘本识别API密钥
     */
    private static final String STORYBOOK_API_KEY = "app-FKnUqqbVAFbOXJ6C5GY4zFo1";

    /**
     * 异步分析绘本内容
     * 
     * @param storybookId 绘本ID
     */
    @Async
    @Transactional
    public void analyzeStorybookAsync(Storybook storybook) {
        
        
        try {
            // 调用Dify AI进行分析
            String aiResponse = difyLLM.chatWithoutConversation(
                "解析下绘本",
               String.valueOf( storybook.getChildId()),
                Arrays.asList(storybook.getOssUrl()), // 将图片URL传递给AI
                STORYBOOK_API_KEY
            );
            
            log.info("AI分析完成，ID: {}, 响应长度: {}", storybook.getId(), aiResponse != null ? aiResponse.length() : 0);
            
            // 解析AI响应并更新数据库
            if (aiResponse != null && !aiResponse.trim().isEmpty()) {
                parseAndUpdateStorybook(storybook, aiResponse);
            } else {
                log.warn("AI响应为空，绘本分析失败，ID: {}", storybook.getId());
            }
            
        } catch (Exception e) {
            log.error("绘本异步分析失败，ID: {}, 错误: {}", storybook.getId(), e.getMessage(), e);
        }
    }
    
    
    /**
     * 解析AI响应并更新绘本数据
     * 
     * @param storybook 绘本对象
     * @param aiResponse AI响应内容
     */
    private void parseAndUpdateStorybook(Storybook storybook, String aiResponse) {
        try {
            // 尝试解析JSON响应
            JsonNode jsonResponse = objectMapper.readTree(aiResponse);
            
            // 提取各字段
            String story = extractFieldValue(jsonResponse, "story");
            String description = extractFieldValue(jsonResponse, "description");
            String questions = extractFieldValue(jsonResponse, "questions");
            String recognizedTitle = extractFieldValue(jsonResponse, "recognizedTitle");
            
            // 更新绘本信息
            boolean updated = false;
            
            if (story != null && !story.trim().isEmpty()) {
                storybook.setStory(story.trim());
                updated = true;
                log.info("更新绘本story字段，ID: {}, 长度: {}", storybook.getId(), story.length());
            }
            
            if (description != null && !description.trim().isEmpty()) {
                storybook.setDescription(description.trim());
                updated = true;
                log.info("更新绘本description字段，ID: {}, 内容: {}", storybook.getId(), description.trim());
            }
            
            if (questions != null && !questions.trim().isEmpty()) {
                storybook.setQuestions(questions.trim());
                updated = true;
                log.info("更新绘本questions字段，ID: {}, 内容: {}", storybook.getId(), questions.trim());
            }
            
            if (recognizedTitle != null && !recognizedTitle.trim().isEmpty()) {
                storybook.setRecognizedTitle(recognizedTitle.trim());
                storybook.setTitleRecognized(true);
                updated = true;
                log.info("更新绘本标题，ID: {}, 标题: {}", storybook.getId(), recognizedTitle.trim());
            }
            
            // 保存更新
            if (updated) {
                storybookRepository.save(storybook);
                log.info("绘本AI分析完成并保存，ID: {}", storybook.getId());
            } else {
                log.warn("未从AI响应中提取到有效信息，ID: {}, 响应: {}", storybook.getId(), aiResponse);
            }
            
        } catch (Exception e) {
            log.error("解析AI响应失败，ID: {}, 响应: {}, 错误: {}", storybook.getId(), aiResponse, e.getMessage());
            
            // 如果JSON解析失败，尝试直接保存响应内容
            if (aiResponse.length() > 100) {
                storybook.setStory(aiResponse);
                storybookRepository.save(storybook);
                log.info("JSON解析失败，直接保存AI响应到story字段，ID: {}", storybook.getId());
            }
        }
    }
    
    /**
     * 从JSON节点中提取字段值
     * 
     * @param jsonNode JSON节点
     * @param fieldName 字段名
     * @return 字段值，如果不存在或为空则返回null
     */
    private String extractFieldValue(JsonNode jsonNode, String fieldName) {
        JsonNode fieldNode = jsonNode.get(fieldName);
        if (fieldNode != null && !fieldNode.isNull()) {
            String value = fieldNode.asText();
            return value.isEmpty() ? null : value;
        }
        return null;
    }
} 