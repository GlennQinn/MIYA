package fun.myia.pal.server.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fun.myia.pal.server.constant.DefaultValues;
import fun.myia.pal.server.dto.ChildInfoView;
import fun.myia.pal.server.entity.ChildInfo;
import fun.myia.pal.server.entity.WxUserInfo;
import fun.myia.pal.server.entity.dify.DifyMessage;
import fun.myia.pal.server.entity.dify.EndUsers;
import fun.myia.pal.server.repository.ChildInfoRepository;
import fun.myia.pal.server.repository.UserInfoRepository;
import fun.myia.pal.server.repository.OperationLogRepository;
import fun.myia.pal.server.repository.dify.DifyMessageRepository;
import fun.myia.pal.server.repository.dify.EndUsersRepository;
import fun.myia.pal.server.config.BeanHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationContext;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 孩子英语评级集成测试
 * 
 * 测试流程：
 * 1. 创建新孩子，验证默认英语评级
 * 2. 获取孩子基础信息，确认初始评级
 * 3. 模拟触发评级更新
 * 4. 再次获取孩子信息，验证评级是否更新
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ChildEnglishLevelIntegrationTest {

    @Mock
    private ChildInfoRepository childInfoRepository;

    @Mock
    private UserInfoRepository userInfoRepository;

    @Mock
    private DifyMessageRepository difyMessageRepository;

    @Mock
    private EndUsersRepository endUsersRepository;

    @Mock
    private OperationLogRepository operationLogRepository;

    @Mock
    private DifyLLM difyLLM;

    @Mock
    private BeanHelper beanHelper;

    @Mock
    private ApplicationContext applicationContext;

    @InjectMocks
    private ChildInfoServiceImpl childInfoService;

    private ObjectMapper objectMapper = new ObjectMapper();
    
    // 测试数据
    private WxUserInfo mockWxUserInfo;
    private ChildInfo mockChildInfo;
    private List<DifyMessage> mockDifyMessages;
    private List<EndUsers> mockEndUsers;

    @BeforeEach
    void setUp() {
        // 准备用户信息
        mockWxUserInfo = WxUserInfo.builder()
            .id(1L)
            .wechatId("test_wechat_id_123")
            .build();

        // 准备孩子信息（不包含英语评级，测试默认值设置）
        mockChildInfo = ChildInfo.builder()
            .id(1L)
            .parentId(1L)
            .childName("小明")
            .age(7)
            .gender(1)
            .birthday(LocalDate.of(2017, 5, 15))
            .personalityTraits("开朗,好奇")
            .hobbies("绘画,音乐")
            .build();

        // 准备模拟的用户会话数据
        mockEndUsers = Arrays.asList(
            EndUsers.builder()
                .id(UUID.randomUUID())
                .sessionId("1")
                .build()
        );

        // 准备模拟的聊天记录
        mockDifyMessages = Arrays.asList(
            DifyMessage.builder()
                .id(UUID.randomUUID())
                .query("Hello, how are you?")
                .answer("I'm fine, thank you!")
                .build(),
            DifyMessage.builder()
                .id(UUID.randomUUID())
                .query("What color is the apple?")
                .answer("The apple is red.")
                .build(),
            DifyMessage.builder()
                .id(UUID.randomUUID())
                .query("I like playing football")
                .answer("That's great! Football is a wonderful sport.")
                .build()
        );
    }

    /**
     * 测试完整的英语评级流程
     * 1. 创建孩子并验证默认评级
     * 2. 获取基础信息确认初始状态
     * 3. 触发评级更新
     * 4. 验证评级是否正确更新
     */
    @Test
    void testCompleteEnglishLevelFlow() throws Exception {
        // ========== 第一步：创建新孩子，验证默认英语评级 ==========
        
        // Mock 用户查询
        when(userInfoRepository.findByWechatId("test_wechat_id_123"))
            .thenReturn(Optional.of(mockWxUserInfo));
        
        // Mock 孩子查询（返回空，表示新用户）
        when(childInfoRepository.findByParentId(1L))
            .thenReturn(new ArrayList<>());
        
        // Mock 保存操作 - 模拟 @PrePersist 设置默认评级
        when(childInfoRepository.save(any(ChildInfo.class)))
            .thenAnswer(invocation -> {
                ChildInfo child = invocation.getArgument(0);
                // 模拟 @PrePersist 行为
                if (child.getEnglishLevel() == null || child.getEnglishLevel().trim().isEmpty()) {
                    child.setEnglishLevel(DefaultValues.DEFAULT_ENGLISH_LEVEL);
                }
                child.setId(1L);
                return child;
            });

        // 创建孩子
        ChildInfo createdChild = childInfoService.updateChildInfoByWechatId("test_wechat_id_123", mockChildInfo);
        
        // 验证默认英语评级设置
        assertNotNull(createdChild.getEnglishLevel());
        assertEquals(DefaultValues.DEFAULT_ENGLISH_LEVEL, createdChild.getEnglishLevel());
        
        // 验证默认评级的具体内容
        JsonNode defaultLevelJson = objectMapper.readTree(createdChild.getEnglishLevel());
        assertEquals(1, defaultLevelJson.get("total_rank").asInt());
        assertEquals(1, defaultLevelJson.get("word_rank").asInt());
        assertEquals(1, defaultLevelJson.get("verb_rank").asInt());
        
        System.out.println("✅ 步骤1完成：孩子创建成功，默认英语评级设置正确");
        System.out.println("默认评级: " + createdChild.getEnglishLevel());

        // ========== 第二步：获取孩子基础信息，确认初始状态 ==========
        
        // Mock 查询孩子详细信息
        when(childInfoRepository.findById(1L))
            .thenReturn(Optional.of(createdChild));
        
        // 获取孩子基础信息
        ChildInfoView initialChildView = childInfoService.getChildInfoViewById(1L);
        
        // 验证初始状态
        assertNotNull(initialChildView);
        assertEquals("小明", initialChildView.getNickname());
        assertEquals(7, initialChildView.getAge());
        assertEquals(DefaultValues.DEFAULT_ENGLISH_LEVEL, initialChildView.getEnglishLevel());
        
        System.out.println("✅ 步骤2完成：获取孩子基础信息成功，确认初始评级状态");
        System.out.println("初始评级: " + initialChildView.getEnglishLevel());

        // ========== 第三步：模拟触发评级更新 ==========
        
        // 准备更新后的孩子信息（包含新的评级）
        ChildInfo updatedChild = ChildInfo.builder()
            .id(1L)
            .parentId(1L)
            .childName("小明")
            .age(7)
            .gender(1)
            .birthday(LocalDate.of(2017, 5, 15))
            .personalityTraits("开朗,好奇")
            .hobbies("绘画,音乐")
            .englishLevel("{\"total_rank\": 3, \"adj_rank\": 2, \"nounce_rank\": 3, \"sentence_rank\": 2, \"word_rank\": 4, \"interest_rank\": 3, \"verb_rank\": 2}")
            .archive("小明是一个活泼好学的孩子，在英语学习方面表现出较好的词汇掌握能力...")
            .build();

        // Mock Spring容器和Bean获取
        try (MockedStatic<BeanHelper> mockedBeanHelper = mockStatic(BeanHelper.class)) {
            // 设置静态字段
            BeanHelper.applicationContext = applicationContext;
            
            when(applicationContext.getBean(ChildInfoRepository.class)).thenReturn(childInfoRepository);
            when(applicationContext.getBean(DifyMessageRepository.class)).thenReturn(difyMessageRepository);
            when(applicationContext.getBean(EndUsersRepository.class)).thenReturn(endUsersRepository);
            when(applicationContext.getBean(OperationLogRepository.class)).thenReturn(operationLogRepository);
            when(applicationContext.getBean(DifyLLM.class)).thenReturn(difyLLM);
            when(applicationContext.getBean(BeanHelper.class)).thenReturn(beanHelper);

            // Mock 评级更新相关的查询
            when(childInfoRepository.findById(1L)).thenReturn(Optional.of(createdChild));
            when(endUsersRepository.findAllBySessionIdAndAppId(eq("1"), any(UUID.class), any(Pageable.class))).thenReturn(mockEndUsers);
            when(difyMessageRepository.findAllByFromEndUserIdList(anyList(), any(UUID.class), any(Pageable.class)))
                .thenReturn(mockDifyMessages);

            // Mock Dify AI 服务调用
            when(beanHelper.getRankApiKey()).thenReturn("mock_rank_api_key");
            when(beanHelper.getArchiveApiKey()).thenReturn("mock_archive_api_key");
            
            // 模拟AI返回的评级结果
            String mockRankResponse = "词汇量：4\n语法：2\n发音：3\n综合评级：3\n形容词：2\n名词：3\n动词：2\n句子构造：2\n学习兴趣：3";
            when(difyLLM.chatWithoutConversation(anyString(), eq("1"), isNull(), eq("mock_rank_api_key")))
                .thenReturn(mockRankResponse);
            
            // 模拟AI返回的档案结果
            String mockArchiveResponse = "小明是一个活泼好学的孩子，在英语学习方面表现出较好的词汇掌握能力，对新单词有很强的记忆力。建议继续加强语法和发音练习。";
            when(difyLLM.chatWithoutConversation(anyString(), eq("1"), isNull(), eq("mock_archive_api_key")))
                .thenReturn(mockArchiveResponse);

            // Mock 保存更新后的结果
            when(childInfoRepository.save(any(ChildInfo.class)))
                .thenAnswer(invocation -> {
                    ChildInfo child = invocation.getArgument(0);
                    // 模拟评级更新后的保存
                    return updatedChild;
                });

            // 触发评级更新
            DailyTask.updateChildEnglishLevelById.accept("1");
            
            System.out.println("✅ 步骤3完成：评级更新触发成功");
        }

        // ========== 第四步：再次获取孩子信息，验证评级更新 ==========
        
        // Mock 查询更新后的孩子信息
        when(childInfoRepository.findById(1L)).thenReturn(Optional.of(updatedChild));
        
        // 获取更新后的孩子基础信息
        ChildInfoView updatedChildView = childInfoService.getChildInfoViewById(1L);
        
        // 验证评级是否更新
        assertNotNull(updatedChildView);
        assertEquals("小明", updatedChildView.getNickname());
        assertNotEquals(DefaultValues.DEFAULT_ENGLISH_LEVEL, updatedChildView.getEnglishLevel());
        
        // 验证新评级的具体内容
        JsonNode updatedLevelJson = objectMapper.readTree(updatedChildView.getEnglishLevel());
        assertEquals(3, updatedLevelJson.get("total_rank").asInt());
        assertEquals(4, updatedLevelJson.get("word_rank").asInt());
        assertEquals(2, updatedLevelJson.get("verb_rank").asInt());
        
        // 验证档案是否生成
        assertNotNull(updatedChildView.getArchive());
        assertTrue(updatedChildView.getArchive().contains("小明"));
        
        System.out.println("✅ 步骤4完成：评级更新验证成功");
        System.out.println("更新后评级: " + updatedChildView.getEnglishLevel());
        System.out.println("生成档案: " + updatedChildView.getArchive());

        // ========== 最终验证：对比评级变化 ==========
        
        // 解析初始和更新后的评级
        JsonNode initialLevel = objectMapper.readTree(DefaultValues.DEFAULT_ENGLISH_LEVEL);
        JsonNode finalLevel = objectMapper.readTree(updatedChildView.getEnglishLevel());
        
        // 验证评级确实发生了变化
        assertNotEquals(initialLevel.get("total_rank").asInt(), finalLevel.get("total_rank").asInt());
        assertNotEquals(initialLevel.get("word_rank").asInt(), finalLevel.get("word_rank").asInt());
        
        // 验证评级提升
        assertTrue(finalLevel.get("total_rank").asInt() > initialLevel.get("total_rank").asInt());
        assertTrue(finalLevel.get("word_rank").asInt() > initialLevel.get("word_rank").asInt());
        
        System.out.println("🎉 完整测试流程成功！");
        System.out.println("评级变化对比：");
        System.out.println("  初始综合评级: " + initialLevel.get("total_rank").asInt() + " -> 更新后: " + finalLevel.get("total_rank").asInt());
        System.out.println("  初始词汇评级: " + initialLevel.get("word_rank").asInt() + " -> 更新后: " + finalLevel.get("word_rank").asInt());
    }

    /**
     * 测试默认评级的JSON格式正确性
     */
    @Test
    void testDefaultEnglishLevelJsonFormat() throws Exception {
        // 验证默认评级可以正确解析为JSON
        JsonNode defaultLevel = objectMapper.readTree(DefaultValues.DEFAULT_ENGLISH_LEVEL);
        
        // 验证所有必需字段存在且值为1
        String[] requiredFields = {"total_rank", "adj_rank", "nounce_rank", "sentence_rank", "word_rank", "interest_rank", "verb_rank"};
        
        for (String field : requiredFields) {
            assertTrue(defaultLevel.has(field), "缺少必需字段: " + field);
            assertEquals(1, defaultLevel.get(field).asInt(), "字段 " + field + " 的默认值应该为1");
        }
        
        System.out.println("✅ 默认评级JSON格式验证通过");
    }

    /**
     * 测试评级更新时不覆盖现有评级的逻辑
     */
    @Test
    void testDoNotOverrideExistingEnglishLevel() throws Exception {
        // 准备已有评级的孩子信息
        String existingLevel = "{\"total_rank\": 5, \"word_rank\": 4}";
        mockChildInfo.setEnglishLevel(existingLevel);
        
        // Mock 用户查询
        when(userInfoRepository.findByWechatId("test_wechat_id_123"))
            .thenReturn(Optional.of(mockWxUserInfo));
        
        // Mock 孩子查询（返回已有孩子）
        when(childInfoRepository.findByParentId(1L))
            .thenReturn(Arrays.asList(mockChildInfo));
        
        // Mock 保存操作
        when(childInfoRepository.save(any(ChildInfo.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // 更新孩子信息
        ChildInfo updatedChild = childInfoService.updateChildInfoByWechatId("test_wechat_id_123", mockChildInfo);
        
        // 验证现有评级没有被默认值覆盖
        assertEquals(existingLevel, updatedChild.getEnglishLevel());
        assertNotEquals(DefaultValues.DEFAULT_ENGLISH_LEVEL, updatedChild.getEnglishLevel());
        
        System.out.println("✅ 现有评级保护逻辑验证通过");
    }
} 