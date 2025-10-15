package fun.myia.pal.server.service;

import fun.myia.pal.server.entity.dify.DifyMessage;
import fun.myia.pal.server.entity.dify.EndUsers;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 聊天历史服务接口
 * 提供通过child_id查询对话记录的功能
 */
public interface ChatHistoryService {

    /**
     * 通过child_id查找某一天的对话session列表
     *
     * @param childId 孩子ID
     * @param appIds  应用ID列表，用于过滤特定应用的消息
     * @return 该孩子在指定日期的所有session用户列表
     */
    List<EndUsers> getEndUserByChildId(Long childId, List<UUID> appIds);

    /**
     * 通过session用户ID列表获取所有对话记录
     *
     * @param endUserIds session用户ID列表
     * @param appIds     应用ID列表，用于过滤特定应用的消息
     * @return 对话记录列表，按时间倒序排列
     */
    List<DifyMessage> getMessagesByEndUserIds(List<UUID> endUserIds, List<UUID> appIds);

    /**
     * 通过child_id和日期直接获取对话记录
     *
     * @param childId 孩子ID
     * @param date    查询的日期
     * @param appIds  应用ID列表，用于过滤特定应用的消息
     * @return 该孩子在指定日期的所有对话记录
     */
    List<DifyMessage> getChatHistoryByChildIdAndDate(Long childId, LocalDate date, List<UUID> appIds);

    /**
     * 通过child_id获取最近几天的对话记录
     *
     * @param childId 孩子ID
     * @param days    获取最近几天的记录，默认7天
     * @param appIds  应用ID列表，用于过滤特定应用的消息
     * @return 该孩子最近几天的对话记录
     */
    List<DifyMessage> getAllChatHistoryByChildId(Long childId, Integer days, List<UUID> appIds);

    /**
     * 获取指定孩子的历史聊天记录总数
     *
     * @param childId 孩子ID
     * @param appIds  应用ID列表，用于过滤特定应用的消息
     * @return 该孩子的历史聊天记录总数
     */
    Long getChatHistoryCountByChildId(Long childId, List<UUID> appIds);

    /**
     * 通过child_id获取指定时间之后的对话记录
     *
     * @param childId   孩子ID
     * @param afterTime 起始时间，只获取此时间之后的记录
     * @param appIds    应用ID列表，用于过滤特定应用的消息
     * @return 该孩子在指定时间之后的对话记录
     */
    List<DifyMessage> getAllChatHistoryByChildIdAfterTime(Long childId, LocalDateTime afterTime, List<UUID> appIds);
} 