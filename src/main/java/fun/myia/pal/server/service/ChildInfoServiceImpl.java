package fun.myia.pal.server.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import com.alibaba.fastjson2.JSON;
import fun.myia.pal.server.constant.DefaultValues;
import fun.myia.pal.server.entity.*;
import fun.myia.pal.server.repository.ChildInfoRepository;
import fun.myia.pal.server.repository.UserInfoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class ChildInfoServiceImpl implements ChildInfoService {
    private final ChildInfoRepository childInfoRepository;
    private final UserInfoRepository userInfoRepository;
    private final RedissonClient redissonClient;

    // 标准语速：每秒 4.3 个等效汉字double
    private static final Double standardSpeed = 3.0;
    // 限制语速倍数映射范围：0.8x ~ 1.5x
    private static final Double minSpeedRatio = 0.8;
    private static final Double maxSpeedRatio = 1.5;

    // 对应的 TTS 参数范围：-20 ~ 50
    private static final Integer minParam = -20;
    private static final Integer maxParam = 50;

    // 分布式锁的键前缀
    private static final String ASSESSMENT_LOCK_PREFIX = "assessment:lock:child:";
    // 锁的过期时间（10分钟，确保即使任务异常也能自动释放）
    private static final long LOCK_EXPIRE_TIME = 10;
    private static final TimeUnit LOCK_TIME_UNIT = TimeUnit.MINUTES;

    @Autowired
    public ChildInfoServiceImpl(ChildInfoRepository childInfoRepository,
                                UserInfoRepository userInfoRepository,
                                @Autowired(required = false) RedissonClient redissonClient) {
        this.childInfoRepository = childInfoRepository;
        this.userInfoRepository = userInfoRepository;
        this.redissonClient = redissonClient;
    }

    @Override
    public ChildInfo getChildInfoViewById(Long id) {
        return childInfoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("ChildInfo not found"));
    }

    @Override
    public Double updateSpeakingInfo(Long id, AsrResult asrResult) {

        if (asrResult == null) {
            throw new RuntimeException("AsrResult is null");
        }

        // 分别计算中文字数和英文单词数
        int chineseCharCount = 0;
        int englishWordCount = 0;

        for (WordListItem word : asrResult.getWordList()) {
            String wordStr = word.getWord();
            if (wordStr.isEmpty()) {
                continue;
            }

            // 记录英文单词数
            if (wordStr.matches("[a-zA-Z]+")) {
                englishWordCount++;
            }
            // 记录中文字符数
            else {
                for (int i = 0; i < wordStr.length(); ) {
                    int codePoint = wordStr.codePointAt(i);
                    if ((codePoint >= 0x4E00 && codePoint <= 0x9FFF) ||
                            (codePoint >= 0x3400 && codePoint <= 0x4DBF) ||
                            (codePoint >= 0x20000 && codePoint <= 0x2A6DF)) {
                        chineseCharCount++;
                    }
                    i += Character.charCount(codePoint);
                }
            }
        }

        // 计算用户的语速，一个英文单词的信息量约等于1.5个汉字，（汉字数 + 英文单词数 * 1.5）/ 1000 = 用户语速
        double userSpeed = (chineseCharCount + englishWordCount * 1.5) / (asrResult.getEndTime() - asrResult.getStartTime()) * 1000;
        log.info("用户语速计算- {}, 中文字符数:{}, 英文单词数:{}, 最终语速:{}", asrResult.getVoiceTextStr(), chineseCharCount, englishWordCount, userSpeed);

        // todo 展开更细节的计算

        // 获取儿童信息
        ChildInfo child = childInfoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("ChildInfo not found"));

        SpeakingInfo speakingInfo = new SpeakingInfo();
        if (child.getSpeakingSpeed() != null) {
            speakingInfo = JSON.parseObject(child.getSpeakingSpeed(), SpeakingInfo.class);
        }

        // 记录当前轮次说出的字数和时长
        speakingInfo.setWordNumber((long) (speakingInfo.getWordNumber() + chineseCharCount + englishWordCount * 1.5));
        speakingInfo.setDuration(speakingInfo.getDuration() + (asrResult.getEndTime() - asrResult.getStartTime()));

        child.setSpeakingSpeed(JSON.toJSONString(speakingInfo));
        // 更新数据
        childInfoRepository.save(child);

        return userSpeed;
    }

    @Override
    public Integer calculateTtsSpeed(Long id) {
        // 获取儿童信息
        ChildInfo child = childInfoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("ChildInfo not found"));

        if (child.getSpeakingSpeed() == null) {
            throw new RuntimeException("SpeakingSpeed is null");
        }

        SpeakingInfo speakingInfo = JSON.parseObject(child.getSpeakingSpeed(), SpeakingInfo.class);
        // 默认TTS语速为1.0倍速，映射到TTS倍速的数值为0
        if (speakingInfo.getDuration() == 0 || speakingInfo.getWordNumber() == 0) {
            return 0;
        }

        // 计算用户语速相对于标准语速的倍数
        double speedRatio = (double) speakingInfo.getWordNumber() / speakingInfo.getDuration() * 1000 / standardSpeed;

        // 限制语速倍数在指定范围内
        if (speedRatio < minSpeedRatio) {
            speedRatio = minSpeedRatio;
        } else if (speedRatio > maxSpeedRatio) {
            speedRatio = maxSpeedRatio;
        }

        // 线性映射到 TTS 参数范围
        double ttsSpeedParam = (speedRatio - minSpeedRatio) / (maxSpeedRatio - minSpeedRatio) * (maxParam - minParam) + minParam;

        try {
            int roundedSpeed = Math.toIntExact(Math.round(ttsSpeedParam));
            log.info("用户:{}, TTS语速: {}", child.getId(), roundedSpeed);
            return roundedSpeed;
        } catch (ArithmeticException e) {
            log.error("计算TTS语速异常：{}", e.getMessage());
            return 0;
        }
    }

    @Override
    public List<ChildInfo> getChildInfoByWechatId(String wechatId) {

        // 参数校验
        if (wechatId == null || wechatId.isEmpty()) {
            throw new IllegalArgumentException("wechatId must not be null or empty");
        }

        // 查询用户信息
        WxUserInfo wxUserInfo = userInfoRepository.findByWechatId(wechatId)
                .orElseThrow(() -> {
                    log.warn("UserInfo not found for wechatId: {}", wechatId);
                    return new EntityNotFoundException("UserInfo not found");
                });

        List<ChildInfo> childInfos = childInfoRepository.findByParentId(wxUserInfo.getId());

        if (childInfos == null) {
            log.warn("No ChildInfo found for userId: {}", wxUserInfo.getId());
            throw new EntityNotFoundException("No child info found");
        }

        return childInfos;
    }

    /**
     * 通过微信ID更新孩子信息
     * <p>
     * 功能说明：
     * - 根据微信ID查找对应的孩子信息
     * - 如果孩子不存在则创建新的孩子记录并设置默认英语评级
     * - 如果孩子存在则更新现有信息
     *
     * @param wechatId  微信ID（openid）
     * @param childInfo 要更新的孩子信息对象
     * @return 更新后的孩子信息
     * @throws Exception 如果更新过程中发生错误
     */
    @Override
    public ChildInfo updateChildInfoByWechatId(String wechatId, ChildInfo childInfo) throws Exception {
        // 参数校验
        if (wechatId == null || wechatId.isEmpty()) {
            throw new IllegalArgumentException("wechatId must not be null or empty");
        }
        if (childInfo == null) {
            throw new IllegalArgumentException("childInfo must not be null");
        }

        // 查询用户信息
        WxUserInfo wxUserInfo = userInfoRepository.findByWechatId(wechatId)
                .orElseThrow(() -> {
                    log.warn("UserInfo not found for wechatId: {}", wechatId);
                    return new EntityNotFoundException("UserInfo not found");
                });

        // 查找该用户下的所有孩子
        List<ChildInfo> existingChildren = childInfoRepository.findByParentId(wxUserInfo.getId());

        // 如果没有找到对应的孩子信息，创建新的
        if (existingChildren == null || existingChildren.isEmpty()) {
            // 设置家长ID
            childInfo.setParentId(wxUserInfo.getId());

            // 确保新创建的孩子有默认的英语评级
            // 注意：@PrePersist 方法会在保存时自动设置，这里是额外的保障
            if (childInfo.getEnglishLevel() == null || childInfo.getEnglishLevel().trim().isEmpty()) {
                childInfo.setEnglishLevel(DefaultValues.DEFAULT_ENGLISH_LEVEL);
                log.info("为新创建的孩子设置默认英语评级: parentId={}, englishLevel={}",
                        wxUserInfo.getId(), DefaultValues.DEFAULT_ENGLISH_LEVEL);
            }

            return childInfoRepository.save(childInfo);
        }

        // 如果找到了孩子信息，更新第一个孩子的信息
        ChildInfo existingChild = existingChildren.get(0);

        // 更新需要更新的字段，保留原有的ID和创建时间
        // 注意：这里不会覆盖已有的英语评级，除非传入的childInfo明确设置了新的评级
        BeanUtil.copyProperties(childInfo, existingChild, false, CopyOptions.create().setIgnoreNullValue(true).setIgnoreError(true));

        return childInfoRepository.save(existingChild);
    }

    @Override
    public boolean isAssessmentTaskRunning(String childId) {
        // 如果没有配置Redisson，则认为没有任务在运行（单机模式）
        if (redissonClient == null) {
            log.debug("Redisson未配置，单机模式下认为没有评估任务运行，childId: {}", childId);
            return false;
        }

        String lockKey = ASSESSMENT_LOCK_PREFIX + childId;
        RLock lock = redissonClient.getLock(lockKey);

        // 检查锁是否被持有（表示有任务在运行）
        boolean isLocked = lock.isLocked();
        log.debug("检查评估任务状态，childId: {}, 任务运行中: {}", childId, isLocked);
        return isLocked;
    }

    @Override
    @Async
    public void triggerEnglishAssessmentAsync(String childId) {
        // 如果没有配置Redisson，直接执行任务（单机模式）
        if (redissonClient == null) {
            log.info("Redisson未配置，单机模式下直接执行英语评估任务，childId: {}", childId);
            try {
                DailyTask.updateChildEnglishLevelById.accept(childId);
                log.info("英语评估任务完成，childId: {}", childId);
            } catch (Exception e) {
                log.error("英语评估任务执行失败，childId: {}, error: {}", childId, e.getMessage(), e);
            }
            return;
        }

        String lockKey = ASSESSMENT_LOCK_PREFIX + childId;
        RLock lock = redissonClient.getLock(lockKey);

        try {
            // 尝试获取分布式锁，等待时间为0（立即返回），锁过期时间为10分钟
            boolean acquired = lock.tryLock(0, LOCK_EXPIRE_TIME, LOCK_TIME_UNIT);

            if (!acquired) {
                log.warn("英语评估任务已在其他节点运行中，跳过执行，childId: {}", childId);
                return;
            }

            log.info("成功获取分布式锁，开始异步执行英语评估任务，childId: {}", childId);

            try {
                // 调用DailyTask中的评级逻辑
                DailyTask.updateChildEnglishLevelById.accept(childId);
                log.info("英语评估任务完成，childId: {}", childId);
            } catch (Exception e) {
                log.error("英语评估任务执行失败，childId: {}, error: {}", childId, e.getMessage(), e);
            }

        } catch (InterruptedException e) {
            log.error("获取分布式锁被中断，childId: {}, error: {}", childId, e.getMessage());
            Thread.currentThread().interrupt(); // 恢复中断状态
        } catch (Exception e) {
            log.error("分布式锁操作异常，childId: {}, error: {}", childId, e.getMessage(), e);
        } finally {
            // 释放分布式锁
            if (lock.isHeldByCurrentThread()) {
                try {
                    lock.unlock();
                    log.info("英语评估任务分布式锁已释放，childId: {}", childId);
                } catch (Exception e) {
                    log.error("释放分布式锁失败，childId: {}, error: {}", childId, e.getMessage(), e);
                }
            }
        }
    }

    @Override
    public void updateAccompanyTime(Long id, Long time) {
        // 获取儿童信息
        ChildInfo child = childInfoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("ChildInfo not found"));

        if (child.getSpeakingSpeed() == null) {
            throw new RuntimeException("SpeakingSpeed is null");
        }

        // 累计陪伴时长
        child.setAccompanyTime(child.getAccompanyTime() + time);

        // 更新数据
        childInfoRepository.save(child);
    }

    @Override
    public void saveManualAssessment(Long id, EnglishRating manualRating) {
        // 参数校验
        if (id == null) {
            throw new IllegalArgumentException("孩子ID不能为空");
        }
        if (manualRating == null) {
            throw new IllegalArgumentException("评级数据不能为空");
        }
        if (!manualRating.isValid()) {
            throw new IllegalArgumentException("评级数据无效，请确保所有维度都有有效值");
        }

        // 获取儿童信息
        ChildInfo child = childInfoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("未找到孩子信息"));

        // 将手动评级转换为JSON字符串
        String manualRatingJson = DefaultValues.toJsonString(manualRating);

        // 保存手动评级结果
        child.setManualEnglishLevel(manualRatingJson);
        childInfoRepository.save(child);

        log.info("手动评级保存成功 - childId: {}, rating: {}", id, manualRatingJson);
    }

    @Override
    public void clearManualAssessment(Long id) {
        // 参数校验
        if (id == null) {
            throw new IllegalArgumentException("孩子ID不能为空");
        }

        // 获取儿童信息
        ChildInfo child = childInfoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("未找到孩子信息"));

        // 清空手动评级结果
        child.setManualEnglishLevel(null);
        childInfoRepository.save(child);

        log.info("手动评级已清空 - childId: {}", id);
    }

    @Override
    public boolean updateChatDeleteTime(Long childId, LocalDateTime deleteTime) {
        // 参数校验
        if (childId == null) {
            throw new IllegalArgumentException("孩子ID不能为空");
        }
        if (deleteTime == null) {
            throw new IllegalArgumentException("删除时间不能为空");
        }

        try {
            // 获取儿童信息
            ChildInfo child = childInfoRepository.findById(childId)
                    .orElseThrow(() -> new RuntimeException("未找到孩子信息"));

            // 更新聊天记录删除时间
            child.setChatDeleteTime(deleteTime);
            childInfoRepository.save(child);

            log.info("聊天记录删除时间更新成功 - childId: {}, deleteTime: {}", childId, deleteTime);
            return true;
        } catch (Exception e) {
            log.error("更新聊天记录删除时间失败 - childId: {}, deleteTime: {}, error: {}", 
                    childId, deleteTime, e.getMessage(), e);
            return false;
        }
    }

    @Override
    public LocalDateTime getChatDeleteTime(Long childId) {
        // 参数校验
        if (childId == null) {
            throw new IllegalArgumentException("孩子ID不能为空");
        }

        try {
            // 获取儿童信息
            ChildInfo child = childInfoRepository.findById(childId)
                    .orElse(null);

            if (child == null) {
                log.warn("未找到孩子信息 - childId: {}", childId);
                return null;
            }

            LocalDateTime deleteTime = child.getChatDeleteTime();
            log.debug("获取聊天记录删除时间 - childId: {}, deleteTime: {}", childId, deleteTime);
            return deleteTime;
        } catch (Exception e) {
            log.error("获取聊天记录删除时间失败 - childId: {}, error: {}", childId, e.getMessage(), e);
            return null;
        }
    }
}
