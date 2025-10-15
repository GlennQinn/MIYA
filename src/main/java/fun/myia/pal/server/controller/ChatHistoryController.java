package fun.myia.pal.server.controller;

import fun.myia.pal.server.config.AppConfig;
import fun.myia.pal.server.entity.dify.DifyMessage;
import fun.myia.pal.server.entity.dify.EndUsers;
import fun.myia.pal.server.service.ChatHistoryService;
import fun.myia.pal.server.service.ChildInfoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 聊天历史控制器
 * 提供聊天历史查询的REST API
 */
@RestController
@RequestMapping("/api/chat-history")
@Slf4j
public class ChatHistoryController {

    private final ChatHistoryService chatHistoryService;
    private final AppConfig appConfig;
    private final ChildInfoService childInfoService;

    @Autowired
    public ChatHistoryController(ChatHistoryService chatHistoryService, AppConfig appConfig, ChildInfoService childInfoService) {
        this.chatHistoryService = chatHistoryService;
        this.appConfig = appConfig;
        this.childInfoService = childInfoService;
    }

    /**
     * 获取指定孩子在某一天的聊天记录
     * GET /api/chat-history/messages/{childId}?date=2024-01-01
     * GET /api/chat-history/messages/{childId}?date=2024-01-01&appIds=xxx-xxx,yyy-yyy
     */
    @GetMapping("/messages/{childId}")
    public ResponseEntity<List<DifyMessage>> getChatHistoryByChildIdAndDate(
            @PathVariable Long childId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) List<UUID> appIds) {

        List<UUID> targetAppIds = appIds != null && !appIds.isEmpty() ? appIds : appConfig.getDefaultAppIds();
        List<DifyMessage> messages = chatHistoryService.getChatHistoryByChildIdAndDate(childId, date, targetAppIds);
        return ResponseEntity.ok(messages);
    }

    /**
     * 获取指定孩子的聊天记录（默认最近7天）
     * GET /api/chat-history/messages/{childId}/all
     * GET /api/chat-history/messages/{childId}/all?days=7&appIds=xxx-xxx,yyy-yyy&afterTime=2024-01-01T10:00:00
     */
    @GetMapping("/messages/{childId}/all")
    public ResponseEntity<List<DifyMessage>> getAllChatHistoryByChildId(
            @PathVariable Long childId,
            @RequestParam(required = false, defaultValue = "7") Integer days,
            @RequestParam(required = false) List<UUID> appIds,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime afterTime) {

        List<UUID> targetAppIds = appIds != null && !appIds.isEmpty() ? appIds : appConfig.getDefaultAppIds();
        
        // 获取聊天记录删除时间和7天前的时间，取较近的时间作为起始时间
        LocalDateTime startTime = calculateStartTime(childId, days, afterTime);
        
        List<DifyMessage> messages = chatHistoryService.getAllChatHistoryByChildIdAfterTime(childId, startTime, targetAppIds);
        return ResponseEntity.ok(messages);
    }

    /**
     * 根据EndUser ID列表获取消息记录
     * POST /api/chat-history/messages/by-user-ids?appIds=xxx-xxx,yyy-yyy
     * Body: ["uuid1", "uuid2", "uuid3"]
     */
    @PostMapping("/messages/by-user-ids")
    public ResponseEntity<List<DifyMessage>> getMessagesByEndUserIds(
            @RequestBody List<UUID> endUserIds,
            @RequestParam(required = false) List<UUID> appIds) {

        List<UUID> targetAppIds = appIds != null && !appIds.isEmpty() ? appIds : appConfig.getDefaultAppIds();
        List<DifyMessage> messages = chatHistoryService.getMessagesByEndUserIds(endUserIds, targetAppIds);
        return ResponseEntity.ok(messages);
    }

    /**
     * 获取指定孩子的历史聊天记录总数
     * GET /api/chat-history/count/{childId}
     * GET /api/chat-history/count/{childId}?appIds=xxx-xxx,yyy-yyy
     */
    @GetMapping("/count/{childId}")
    public ResponseEntity<Long> getChatHistoryCountByChildId(
            @PathVariable Long childId,
            @RequestParam(required = false) List<UUID> appIds) {

        List<UUID> targetAppIds = appIds != null && !appIds.isEmpty() ? appIds : appConfig.getDefaultAppIds();
        Long count = chatHistoryService.getChatHistoryCountByChildId(childId, targetAppIds);
        return ResponseEntity.ok(count);
    }

    /**
     * 一键删除聊天记录
     * POST /api/chat-history/delete-all
     * Body: {"childId": 123, "deleteTime": "2024-01-01T10:00:00"}
     */
    @PostMapping("/delete-all")
    public ResponseEntity<Map<String, Object>> deleteAllChatRecords(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long childId = Long.valueOf(request.get("childId").toString());
            LocalDateTime deleteTime = LocalDateTime.parse(request.get("deleteTime").toString());
            
            log.info("收到一键删除请求，childId: {}, deleteTime: {}", childId, deleteTime);
            
            // 更新child_info表中的chat_delete_time字段
            boolean success = childInfoService.updateChatDeleteTime(childId, deleteTime);
            
            if (success) {
                response.put("success", true);
                response.put("message", "删除成功");
                response.put("deleteTime", deleteTime.toString());
                log.info("聊天记录删除成功，childId: {}, deleteTime: {}", childId, deleteTime);
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "删除失败，未找到对应的孩子信息");
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            log.error("一键删除聊天记录失败", e);
            response.put("success", false);
            response.put("message", "删除失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 计算获取聊天记录的起始时间
     * 比较删除时间和指定天数前的时间，取较近的时间
     */
    private LocalDateTime calculateStartTime(Long childId, Integer days, LocalDateTime afterTime) {
        // 计算指定天数前的时间
        LocalDateTime daysAgo = LocalDateTime.now().minusDays(days);
        
        // 如果客户端传递了afterTime参数，直接使用
        if (afterTime != null) {
            return afterTime.isAfter(daysAgo) ? afterTime : daysAgo;
        }
        
        // 获取用户的聊天记录删除时间
        LocalDateTime chatDeleteTime = childInfoService.getChatDeleteTime(childId);
        
        // 如果没有删除时间，使用指定天数前的时间
        if (chatDeleteTime == null) {
            return daysAgo;
        }
        
        // 比较删除时间和指定天数前的时间，取较近的时间
        return chatDeleteTime.isAfter(daysAgo) ? chatDeleteTime : daysAgo;
    }
} 