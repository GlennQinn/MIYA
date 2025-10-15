package fun.myia.pal.server.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import fun.myia.pal.server.entity.Storybook;
import fun.myia.pal.server.repository.StorybookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * 绘本AI分析服务测试类
 */
@ExtendWith(MockitoExtension.class)
class StorybookAnalysisServiceTest {

    @Mock
    private StorybookRepository storybookRepository;
    
    @Mock
    private DifyLLM difyLLM;
    
    @InjectMocks
    private StorybookAnalysisService storybookAnalysisService;
    
    private Storybook testStorybook;
    
    @BeforeEach
    void setUp() {
        testStorybook = new Storybook();
        testStorybook.setId(1L);
        testStorybook.setName("测试绘本");
        testStorybook.setOriginalFilename("test.jpg");
        testStorybook.setOssUrl("https://test.oss.com/test.jpg");
        testStorybook.setIsImage(true);
        testStorybook.setWxId("test_wx_id");
        testStorybook.setChildId(1L);
    }
    
    @Test
    void testAnalyzeStorybookAsync_Success() {
        // 准备测试数据
        String mockAiResponse = """
            {
                "story": "小红帽走在森林里遇到了大灰狼。",
                "description": "这是一个关于勇敢小女孩的故事。她穿着红色斗篷去看望奶奶。故事教导我们要小心陌生人。",
                "questions": "1. 小红帽为什么要去森林？ 2. 你觉得小红帽应该怎么应对大灰狼？ 3. 这个故事告诉我们什么道理？",
                "recognizedTitle": "小红帽"
            }
            """;
        
        // Mock repository和服务调用
        when(difyLLM.chatWithoutConversation(anyString(), anyString(), anyList(), anyString()))
            .thenReturn(mockAiResponse);
        
        // 执行测试
        storybookAnalysisService.analyzeStorybookAsync(testStorybook);
        
        // 验证调用
        verify(difyLLM, times(1)).chatWithoutConversation(anyString(), eq("1"), anyList(), eq("app-FKnUqqbVAFbOXJ6C5GY4zFo1"));
        verify(storybookRepository, times(1)).save(any(Storybook.class));
    }
    
    @Test
    void testAnalyzeStorybookAsync_EmptyAiResponse() {
        // Mock空的AI响应
        when(difyLLM.chatWithoutConversation(anyString(), anyString(), anyList(), anyString()))
            .thenReturn("");
        
        // 执行测试
        storybookAnalysisService.analyzeStorybookAsync(testStorybook);
        
        // 验证调用了AI服务但没有保存
        verify(difyLLM, times(1)).chatWithoutConversation(anyString(), anyString(), anyList(), anyString());
        verify(storybookRepository, never()).save(any(Storybook.class));
    }
    
    @Test
    void testAnalyzeStorybookAsync_InvalidJsonResponse() {
        // 准备无效的JSON响应（确保超过100个字符）
        String invalidJsonResponse = "这是一个无效的JSON响应，但内容很长，应该被保存到story字段中。" +
            "这个响应超过了100个字符的限制，所以应该会被直接保存到story字段中而不是被忽略。" +
            "我们需要确保这个字符串足够长，以便触发直接保存到story字段的逻辑。";
        
        // Mock服务调用
        when(difyLLM.chatWithoutConversation(anyString(), anyString(), anyList(), anyString()))
            .thenReturn(invalidJsonResponse);
        
        // 执行测试
        storybookAnalysisService.analyzeStorybookAsync(testStorybook);
        
        // 验证仍然会保存（将响应直接保存到story字段）
        verify(difyLLM, times(1)).chatWithoutConversation(anyString(), anyString(), anyList(), anyString());
        verify(storybookRepository, times(1)).save(any(Storybook.class));
    }
} 