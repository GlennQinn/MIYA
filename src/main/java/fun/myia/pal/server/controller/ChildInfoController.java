package fun.myia.pal.server.controller;

import fun.myia.pal.server.dto.ChildInfoView;
import fun.myia.pal.server.entity.AsrResult;
import fun.myia.pal.server.entity.ChildInfo;
import fun.myia.pal.server.entity.EnglishRating;
import fun.myia.pal.server.service.ChildInfoService;
import fun.myia.pal.server.service.DailyTask;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.List;

@RestController
@RequestMapping("/child")
@Tag(name = "ChildInfo API", description = "操作 Child 信息的接口")
public class ChildInfoController {

    private final ChildInfoService childInfoService;

    @Autowired
    public ChildInfoController(ChildInfoService childInfoService) {
        this.childInfoService = childInfoService;
    }

    @Cacheable(value = "child", key = "#id")
    @GetMapping("/{id}/summary")
    @Operation(summary = "根据 ID 查询孩子基础信息", description = "根据指定的 Child ID 查询Dify需要的信息并返回")
    public ChildInfo getChildSummary(@PathVariable String id) {
        return childInfoService.getChildInfoViewById(Long.valueOf(id));
    }

    @CachePut(value = "child", key = "#id")
    @RequestMapping(path = "/{id}/speaking_rate", method = RequestMethod.POST)
    @Operation(summary = "更新儿童当前对话轮次的语速信息", description = "传入ASR识别结果，更新儿童个体的SpeakingInfo")
    public Double updateChildSpeakingRate(@PathVariable Long id, @RequestBody AsrResult asrResult) {
        return childInfoService.updateSpeakingInfo(id, asrResult);
    }

    @Cacheable(value = "tts", key = "#id")
    @GetMapping("/{id}/tts_speed")
    @Operation(summary = "获取TTS语速", description = "根据指定的 Child ID 获取针对该儿童的TTS播报语速")
    public Integer getTtsSpeed(@PathVariable Long id) {
        return childInfoService.calculateTtsSpeed(id);
    }

    @Cacheable(value = "childinfo", key = "#wechatId")
    @GetMapping("/search/by-wechat")
    @Operation(summary = "根据微信ID查询该用户下的所有孩子信息", description = "返回该微信ID关联家长名下的所有儿童信息")
    public List<ChildInfo> getChildInfosByWechatId(@RequestParam("wechat-id") String wechatId) throws Exception {
        return childInfoService.getChildInfoByWechatId(wechatId);
    }

    /**
     * 手动触发孩子英语评级更新接口
     * 
     * 功能说明：
     * - 根据孩子ID触发英语水平重新评估
     * - 分析孩子最近200条聊天记录
     * - 调用AI进行英语评级和档案生成
     * - 更新数据库中的评级信息
     * - 异步执行，立即返回提示消息
     * - 防止重复评估任务
     * 
     * 使用场景：
     * - 孩子完成重要学习任务后手动更新评级
     * - 家长或老师主动触发评级更新
     * - 系统管理员进行单个孩子的评级维护
     * 
     * 注意事项：
     * - 需要孩子有足够的聊天记录才能进行评级
     * - 评级过程通常需要5分钟时间
     * - 会清除相关的缓存数据
     * - 同一孩子同时只能有一个评估任务
     * 
     * @param id 孩子的ID（字符串格式）
     * @return 评估状态消息
     */
    @CacheEvict(value = "childinfo", key = "#id")
    @GetMapping("/{id}/trigger_level")
    @Operation(summary = "根据 ID 触发孩子英语评级", description = "根据 ID 触发孩子英语评级，异步执行并立即返回状态")
    public ResponseEntity<String> triggerChildEnglishLevel(@PathVariable String id) {
        try {
            // 检查是否已有评估任务在进行
            boolean isTaskRunning = childInfoService.isAssessmentTaskRunning(id);
            if (isTaskRunning) {
                return ResponseEntity.ok("该孩子的英语评估任务正在进行中，请耐心等待完成后再试");
            }
            
            // 异步启动评估任务
            childInfoService.triggerEnglishAssessmentAsync(id);
            
            return ResponseEntity.ok("英语评估已开始，大模型正在分析对话历史，通常需要5分钟时间完成");
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body("评估任务启动失败：" + e.getMessage());
        }
    }

    /**
     * 通过微信ID更新孩子信息接口
     * 
     * 功能说明：
     * - 根据微信ID查找对应的孩子信息
     * - 更新孩子的基本信息（姓名、年龄、性别、生日等）
     * - 更新兴趣爱好和性格标签
     * - 如果孩子不存在则创建新的孩子记录
     * 
     * @param id 微信ID（openid）
     * @param childInfo 要更新的孩子信息对象
     * @return 更新后的孩子信息
     * @throws Exception 如果更新过程中发生错误
     */
    @PutMapping("/update/{id}")
    @CacheEvict(value = "childinfo", key = "#id")
    @Operation(summary = "通过微信ID更新孩子信息", description = "根据微信ID更新指定孩子的信息")
    public ResponseEntity<ChildInfo> updateChildInfoByWechatId(
            @PathVariable String id,
            @RequestBody ChildInfo childInfo) throws Exception {
        ChildInfo updatedInfo = childInfoService.updateChildInfoByWechatId(id, childInfo);
        return ResponseEntity.ok(updatedInfo);
    }

    @PostMapping("/{id}/accompany_time")
    @CacheEvict(value = "childinfo", key = "#id")
    @Operation(summary = "通过孩子ID更新小伴使用时长", description = "更新多端小伴使用时长，包括硬件和微信小程序")
    public ResponseEntity<String> updateAccompanyTime(@PathVariable Long id, @RequestParam Long time) {

        try {
            childInfoService.updateAccompanyTime(id, time);
            return ResponseEntity.ok("陪伴时长更新成功");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("更新失败：" + e.getMessage());
        }
    }

    @CacheEvict(value = "childinfo", key = "#id")
    @PostMapping("/{id}/manual_assessment")
    @Operation(summary = "保存手动评估结果", description = "保存用户手动设置的英语评级结果")
    public ResponseEntity<String> saveManualAssessment(
            @PathVariable Long id,
            @RequestBody EnglishRating manualRating) {
        try {
            childInfoService.saveManualAssessment(id, manualRating);
            return ResponseEntity.ok("手动评估结果保存成功");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("保存手动评估失败：" + e.getMessage());
        }
    }

    @CacheEvict(value = "childinfo", key = "#id")
    @DeleteMapping("/{id}/manual_assessment")
    @Operation(summary = "清空手动评估结果", description = "清空用户手动设置的英语评级结果，恢复使用自动评估结果")
    public ResponseEntity<String> clearManualAssessment(@PathVariable Long id) {
        try {
            childInfoService.clearManualAssessment(id);
            return ResponseEntity.ok("手动评估结果已清空");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("清空手动评估失败：" + e.getMessage());
        }
    }

}
