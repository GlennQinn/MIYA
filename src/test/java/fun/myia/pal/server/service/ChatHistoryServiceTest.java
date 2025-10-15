package fun.myia.pal.server.service;

import fun.myia.pal.server.entity.dify.DifyMessage;
import fun.myia.pal.server.entity.dify.EndUsers;
import fun.myia.pal.server.repository.dify.DifyMessageRepository;
import fun.myia.pal.server.repository.dify.EndUsersRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatHistoryServiceTest {

    @Mock
    private EndUsersRepository endUsersRepository;

    @Mock
    private DifyMessageRepository difyMessageRepository;

    @InjectMocks
    private ChatHistoryServiceImpl chatHistoryService;

    private Long childId;
    private LocalDate testDate;
    private UUID appId;
    private List<EndUsers> mockEndUsers;
    private List<DifyMessage> mockMessages;

    @BeforeEach
    void setUp() {
        childId = 1L;
        testDate = LocalDate.of(2024, 1, 15);
        appId = UUID.fromString("9a1615b2-cb38-4792-8356-392902b65b5a");

        // 准备模拟的EndUsers数据
        mockEndUsers = Arrays.asList(
                EndUsers.builder()
                        .id(UUID.randomUUID())
                        .sessionId("1")
                        .type("chat")
                        .createdAt(new java.util.Date())
                        .build(),
                EndUsers.builder()
                        .id(UUID.randomUUID())
                        .sessionId("1")
                        .type("chat")
                        .createdAt(new java.util.Date())
                        .build()
        );

        // 准备模拟的DifyMessage数据
        mockMessages = Arrays.asList(
                DifyMessage.builder()
                        .id(UUID.randomUUID())
                        .appId(appId)
                        .fromEndUserId(mockEndUsers.get(0).getId())
                        .query("Hello, how are you?")
                        .answer("I'm fine, thank you!")
                        .createdAt(new java.util.Date())
                        .build(),
                DifyMessage.builder()
                        .id(UUID.randomUUID())
                        .appId(appId)
                        .fromEndUserId(mockEndUsers.get(1).getId())
                        .query("What's the weather like?")
                        .answer("It's sunny today!")
                        .createdAt(new java.util.Date())
                        .build()
        );
    }


    @Test
    void testGetMessagesByEndUserIds() {
        // Given
        List<UUID> endUserIds = Arrays.asList(mockEndUsers.get(0).getId(), mockEndUsers.get(1).getId());
        when(difyMessageRepository.findAllByFromEndUserIdList(eq(endUserIds), eq(appId), any(Pageable.class)))
                .thenReturn(mockMessages);

        // When
        List<DifyMessage> result = chatHistoryService.getMessagesByEndUserIds(endUserIds, appId);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("Hello, how are you?", result.get(0).getQuery());
        assertEquals("What's the weather like?", result.get(1).getQuery());
    }



    @Test
    void testGetMessagesByEndUserIds_EmptyList() {
        // When
        List<DifyMessage> result = chatHistoryService.getMessagesByEndUserIds(Arrays.asList(), appId);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetChatHistoryByChildIdAndDate_WithDateFiltering() {
        // Given
        when(endUsersRepository.findAllBySessionIdAndAppId(eq("1"), eq(appId), any(Pageable.class)))
                .thenReturn(mockEndUsers);
        
        List<UUID> endUserIds = Arrays.asList(mockEndUsers.get(0).getId(), mockEndUsers.get(1).getId());
        when(difyMessageRepository.findAllByFromEndUserIdListAndDate(eq(endUserIds), eq(appId), eq(testDate), any(Pageable.class)))
                .thenReturn(mockMessages);

        // When
        List<DifyMessage> result = chatHistoryService.getChatHistoryByChildIdAndDate(childId, testDate, appId);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("Hello, how are you?", result.get(0).getQuery());
        assertEquals("What's the weather like?", result.get(1).getQuery());
    }

    @Test
    void testGetAllChatHistoryByChildId_WithDaysParameter() {
        // Given
        Integer days = 7;
        when(endUsersRepository.findAllBySessionIdAndAppId(eq("1"), eq(appId), any(Pageable.class)))
                .thenReturn(mockEndUsers);
        
        List<UUID> endUserIds = Arrays.asList(mockEndUsers.get(0).getId(), mockEndUsers.get(1).getId());
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1);
        when(difyMessageRepository.findAllByFromEndUserIdListAndDateRange(eq(endUserIds), eq(appId), eq(startDate), eq(endDate), any(Pageable.class)))
                .thenReturn(mockMessages);

        // When
        List<DifyMessage> result = chatHistoryService.getAllChatHistoryByChildId(childId, days, appId);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("Hello, how are you?", result.get(0).getQuery());
        assertEquals("What's the weather like?", result.get(1).getQuery());
    }

    @Test
    void testGetChatHistoryCountByChildId() {
        // Given
        when(endUsersRepository.findAllBySessionIdAndAppId(eq("1"), eq(appId), any(Pageable.class)))
                .thenReturn(mockEndUsers);
        
        List<UUID> endUserIds = Arrays.asList(mockEndUsers.get(0).getId(), mockEndUsers.get(1).getId());
        Long expectedCount = 5L;
        when(difyMessageRepository.countByFromEndUserIdList(eq(endUserIds), eq(appId)))
                .thenReturn(expectedCount);

        // When
        Long result = chatHistoryService.getChatHistoryCountByChildId(childId, appId);

        // Then
        assertNotNull(result);
        assertEquals(expectedCount, result);
    }

    @Test
    void testGetChatHistoryCountByChildId_NoEndUsers() {
        // Given
        when(endUsersRepository.findAllBySessionIdAndAppId(eq("1"), eq(appId), any(Pageable.class)))
                .thenReturn(Arrays.asList()); // 返回空列表

        // When
        Long result = chatHistoryService.getChatHistoryCountByChildId(childId, appId);

        // Then
        assertNotNull(result);
        assertEquals(0L, result);
    }

} 