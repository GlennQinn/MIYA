package fun.myia.pal.server.service;

import fun.myia.pal.server.entity.AsrResult;
import fun.myia.pal.server.dto.ChildInfoView;
import fun.myia.pal.server.entity.ChildInfo;
import fun.myia.pal.server.entity.EnglishRating;

import java.time.LocalDateTime;
import java.util.List;

public interface ChildInfoService {

    ChildInfo getChildInfoViewById(Long id);

    Double updateSpeakingInfo(Long id, AsrResult asrResult);

    Integer calculateTtsSpeed(Long id);

    List<ChildInfo> getChildInfoByWechatId(String wechatId) throws Exception;
    
    ChildInfo updateChildInfoByWechatId(String wechatId, ChildInfo childInfo) throws Exception;
    
    /**
     * 检查指定孩子是否有评估任务正在运行
     * @param childId 孩子ID
     * @return true表示有任务在运行，false表示没有
     */
    boolean isAssessmentTaskRunning(String childId);
    
    /**
     * 异步触发英语评估任务
     * @param childId 孩子ID
     */
    void triggerEnglishAssessmentAsync(String childId);

    void updateAccompanyTime(Long id, Long time);

    /**
     * 保存用户手动设置的英语评级结果
     * @param id 孩子ID
     * @param manualRating 手动设置的评级结果
     */
    void saveManualAssessment(Long id, EnglishRating manualRating);

    /**
     * 清空用户手动设置的英语评级结果，恢复使用自动评估结果
     * @param id 孩子ID
     */
    void clearManualAssessment(Long id);

    /**
     * 更新孩子的聊天记录删除时间
     * @param childId 孩子ID
     * @param deleteTime 删除时间
     * @return 是否更新成功
     */
    boolean updateChatDeleteTime(Long childId, LocalDateTime deleteTime);

    /**
     * 获取孩子的聊天记录删除时间
     * @param childId 孩子ID
     * @return 删除时间，如果没有设置则返回null
     */
    LocalDateTime getChatDeleteTime(Long childId);
}
