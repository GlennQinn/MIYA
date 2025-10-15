package fun.myia.pal.server.service;

import fun.myia.pal.server.entity.dify.DifyMessage;
import fun.myia.pal.server.entity.dify.EndUsers;
import fun.myia.pal.server.repository.dify.DifyMessageRepository;
import fun.myia.pal.server.repository.dify.EndUsersRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 聊天历史服务实现类
 * 提供通过child_id查询对话记录的功能
 */
@Service
@Slf4j
public class ChatHistoryServiceImpl implements ChatHistoryService {

    private final EndUsersRepository endUsersRepository;
    private final DifyMessageRepository difyMessageRepository;

    // 默认分页配置
    private static final int DEFAULT_PAGE_SIZE = 200;
    private static final Pageable DEFAULT_PAGEABLE = PageRequest.of(0, DEFAULT_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "createdAt"));

    @Autowired
    public ChatHistoryServiceImpl(EndUsersRepository endUsersRepository, DifyMessageRepository difyMessageRepository) {
        this.endUsersRepository = endUsersRepository;
        this.difyMessageRepository = difyMessageRepository;
    }

    @Override
    public List<EndUsers> getEndUserByChildId(Long childId, List<UUID> appIds) {
        log.info("查询child_id={}的用户信息，appIds={}", childId, appIds);

        if (appIds == null || appIds.isEmpty()) {
            log.warn("appIds为空，返回空列表");
            return List.of();
        }

        // 根据child_id作为sessionId查询
        String sessionId = String.valueOf(childId);

        List<EndUsers> allEndUsers = new ArrayList<>();
        for (UUID appId : appIds) {
            List<EndUsers> endUsers = endUsersRepository.findAllBySessionIdAndAppId(sessionId, appId, DEFAULT_PAGEABLE);
            allEndUsers.addAll(endUsers);
        }

        log.info("找到{}个用户信息", allEndUsers.size());
        return allEndUsers;
    }

    @Override
    public List<DifyMessage> getMessagesByEndUserIds(List<UUID> endUserIds, List<UUID> appIds) {
        if (endUserIds == null || endUserIds.isEmpty()) {
            log.warn("endUserIds为空，返回空列表");
            return List.of();
        }

        if (appIds == null || appIds.isEmpty()) {
            log.warn("appIds为空，返回空列表");
            return List.of();
        }

        log.info("查询endUserIds={}的消息记录，appIds={}", endUserIds, appIds);

        List<DifyMessage> allMessages = new ArrayList<>();
        for (UUID appId : appIds) {
            List<DifyMessage> messages = difyMessageRepository.findAllByFromEndUserIdList(endUserIds, appId, DEFAULT_PAGEABLE);
            allMessages.addAll(messages);
        }

        log.info("找到{}条消息记录", allMessages.size());
        return allMessages;
    }

    @Override
    public List<DifyMessage> getChatHistoryByChildIdAndDate(Long childId, LocalDate date, List<UUID> appIds) {
        log.info("查询child_id={}在日期{}的聊天记录，appIds={}", childId, date, appIds);

        if (appIds == null || appIds.isEmpty()) {
            log.warn("appIds为空，返回空列表");
            return List.of();
        }

        // 1. 先获取该孩子的所有会话
        List<EndUsers> endUsers = getEndUserByChildId(childId, appIds);

        if (endUsers.isEmpty()) {
            log.info("child_id={}没有找到该用户", childId);
            return List.of();
        }

        // 2. 提取会话用户ID列表
        List<UUID> endUserIds = endUsers.stream().map(EndUsers::getId).collect(Collectors.toList());

        // 3. 获取所有应用的指定日期的消息记录
        List<DifyMessage> allMessages = new ArrayList<>();
        for (UUID appId : appIds) {
            List<DifyMessage> messages = difyMessageRepository.findAllByFromEndUserIdListAndDate(endUserIds, appId, date, DEFAULT_PAGEABLE);
            allMessages.addAll(messages);
        }
        
        log.info("找到{}条指定日期的消息记录", allMessages.size());
        return allMessages;
    }

    @Override
    public List<DifyMessage> getAllChatHistoryByChildId(Long childId, Integer days, List<UUID> appIds) {
        log.info("查询child_id={}最近{}天的聊天记录，appIds={}", childId, days, appIds);

        if (appIds == null || appIds.isEmpty()) {
            log.warn("appIds为空，返回空列表");
            return List.of();
        }

        // 1. 获取该孩子在所有应用中的会话
        List<EndUsers> allEndUsers = new ArrayList<>();
        for (UUID appId : appIds) {
            String sessionId = String.valueOf(childId);
            List<EndUsers> endUsers = endUsersRepository.findAllBySessionIdAndAppId(sessionId, appId, DEFAULT_PAGEABLE);
            allEndUsers.addAll(endUsers);
        }

        if (allEndUsers.isEmpty()) {
            log.info("child_id={}没有会话记录", childId);
            return List.of();
        }

        // 2. 提取会话用户ID列表
        List<UUID> endUserIds = allEndUsers.stream().map(EndUsers::getId).collect(Collectors.toList());

        // 3. 计算日期范围（最近N天）
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1); // days-1是因为包含今天
        
        log.info("查询日期范围：从 {} 到 {}", startDate, endDate);

        // 4. 获取这些会话在指定日期范围内的消息
        return getMessagesByEndUserIdsAndDateRange(endUserIds, appIds, startDate, endDate);
    }

    /**
     * 根据endUserIds和日期范围获取消息记录
     */
    private List<DifyMessage> getMessagesByEndUserIdsAndDateRange(List<UUID> endUserIds, List<UUID> appIds, LocalDate startDate, LocalDate endDate) {
        if (endUserIds == null || endUserIds.isEmpty()) {
            log.warn("endUserIds为空，返回空列表");
            return List.of();
        }

        if (appIds == null || appIds.isEmpty()) {
            log.warn("appIds为空，返回空列表");
            return List.of();
        }

        log.info("查询endUserIds={}在日期范围{}到{}的消息记录，appIds={}", endUserIds, startDate, endDate, appIds);

        List<DifyMessage> allMessages = new ArrayList<>();
        for (UUID appId : appIds) {
            List<DifyMessage> messages = difyMessageRepository.findAllByFromEndUserIdListAndDateRange(endUserIds, appId, startDate, endDate, DEFAULT_PAGEABLE);
            allMessages.addAll(messages);
        }

        log.info("找到{}条指定日期范围的消息记录", allMessages.size());
        return allMessages;
    }

    @Override
    public Long getChatHistoryCountByChildId(Long childId, List<UUID> appIds) {
        log.info("查询child_id={}的历史聊天记录总数，appIds={}", childId, appIds);

        if (appIds == null || appIds.isEmpty()) {
            log.warn("appIds为空，返回0");
            return 0L;
        }

        // 1. 先获取该孩子的所有会话
        String sessionId = String.valueOf(childId);
        List<EndUsers> allEndUsers = new ArrayList<>();
        for (UUID appId : appIds) {
            List<EndUsers> endUsers = endUsersRepository.findAllBySessionIdAndAppId(sessionId, appId, DEFAULT_PAGEABLE);
            allEndUsers.addAll(endUsers);
        }

        if (allEndUsers.isEmpty()) {
            log.info("child_id={}没有会话记录", childId);
            return 0L;
        }

        // 2. 提取会话用户ID列表
        List<UUID> endUserIds = allEndUsers.stream().map(EndUsers::getId).collect(Collectors.toList());

        // 3. 统计所有应用的消息总数
        Long totalCount = 0L;
        for (UUID appId : appIds) {
            Long count = difyMessageRepository.countByFromEndUserIdList(endUserIds, appId);
            totalCount += count;
        }
        
        log.info("child_id={}的历史聊天记录总数为：{}", childId, totalCount);
        return totalCount;
    }

    @Override
    public List<DifyMessage> getAllChatHistoryByChildIdAfterTime(Long childId, LocalDateTime afterTime, List<UUID> appIds) {
        log.info("查询child_id={}在{}之后的聊天记录，appIds={}", childId, afterTime, appIds);

        if (appIds == null || appIds.isEmpty()) {
            log.warn("appIds为空，返回空列表");
            return List.of();
        }

        // 1. 获取该孩子在所有应用中的会话
        List<EndUsers> allEndUsers = new ArrayList<>();
        for (UUID appId : appIds) {
            String sessionId = String.valueOf(childId);
            List<EndUsers> endUsers = endUsersRepository.findAllBySessionIdAndAppId(sessionId, appId, DEFAULT_PAGEABLE);
            allEndUsers.addAll(endUsers);
        }

        if (allEndUsers.isEmpty()) {
            log.info("child_id={}没有会话记录", childId);
            return List.of();
        }

        // 2. 提取会话用户ID列表
        List<UUID> endUserIds = allEndUsers.stream().map(EndUsers::getId).collect(Collectors.toList());

        // 3. 获取这些会话在指定时间之后的消息
        return getMessagesByEndUserIdsAfterTime(endUserIds, appIds, afterTime);
    }

    /**
     * 根据endUserIds和时间获取消息记录
     */
    private List<DifyMessage> getMessagesByEndUserIdsAfterTime(List<UUID> endUserIds, List<UUID> appIds, LocalDateTime afterTime) {
        if (endUserIds == null || endUserIds.isEmpty()) {
            log.warn("endUserIds为空，返回空列表");
            return List.of();
        }

        if (appIds == null || appIds.isEmpty()) {
            log.warn("appIds为空，返回空列表");
            return List.of();
        }

        log.info("查询endUserIds={}在{}之后的消息记录，appIds={}", endUserIds, afterTime, appIds);

        List<DifyMessage> allMessages = new ArrayList<>();
        for (UUID appId : appIds) {
            List<DifyMessage> messages = difyMessageRepository.findAllByFromEndUserIdListAfterTime(endUserIds, appId, afterTime, DEFAULT_PAGEABLE);
            allMessages.addAll(messages);
        }

        log.info("找到{}条指定时间之后的消息记录", allMessages.size());
        return allMessages;
    }
} 