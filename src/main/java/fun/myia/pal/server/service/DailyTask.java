package fun.myia.pal.server.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import fun.myia.pal.server.config.BeanHelper;
import fun.myia.pal.server.constant.DefaultValues;
import fun.myia.pal.server.constant.OperationLogTypeEnum;
import fun.myia.pal.server.entity.ChildInfo;
import fun.myia.pal.server.entity.EnglishRating;
import fun.myia.pal.server.entity.OperationLog;
import fun.myia.pal.server.entity.dify.DifyMessage;
import fun.myia.pal.server.entity.dify.EndUsers;
import fun.myia.pal.server.repository.ChildInfoRepository;
import fun.myia.pal.server.repository.OperationLogRepository;
import fun.myia.pal.server.repository.dify.DifyMessageRepository;
import fun.myia.pal.server.repository.dify.EndUsersRepository;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Data
@Slf4j
@Component
public class DailyTask implements Runnable {
    private String difyApiKey;

    // 分批获取孩子数上限 - 定时任务处理时每批处理的孩子数量
    public static Integer CHILD_LIMIT = 100;
    // 送去做评级的孩子聊天记录上限 - 用于英语评级分析的最大聊天记录数
    public static Integer MESSAGE_LIMIT = 200;
    // 送去做评级的聊天记录分页配置 - 按创建时间倒序获取最新的聊天记录
    public static Pageable MESSAGE_PAGE = PageRequest.of(0, MESSAGE_LIMIT, Sort.by(Sort.Direction.DESC, "createdAt"));
    // 用户分页配置 - 获取用户会话信息的分页设置
    public static Pageable USERS_PAGE = PageRequest.of(0, MESSAGE_LIMIT, Sort.by(Sort.Direction.DESC, "createdAt"));

    /**
     * 定时任务主方法 - 每天凌晨2点执行
     * 批量处理所有孩子的英语评级更新
     * 使用分页方式避免一次性处理过多数据导致内存问题
     */
    @Override
    @Scheduled(cron = "0 0 2 * * ?")
    public void run() {
        // 在这里实现你的定时任务业务逻辑
        log.info("执行分布式定时任务...start...");

        ChildInfoRepository childInfoRepository = BeanHelper.applicationContext.getBean(ChildInfoRepository.class);
        int childSize = (int) childInfoRepository.count();
        int pageCount = (childSize + CHILD_LIMIT - 1) / CHILD_LIMIT; // 计算总页数
        Pageable pageable = null;

        log.info("分批获取,总孩子数: {}, 页数:{}", childSize, pageCount);
        // 分页处理所有孩子，避免内存溢出
        for (int pageNum = 0; pageNum < pageCount; pageNum++) {
            log.info("分批获取,第{}页", pageNum + 1);
            pageable = PageRequest.of(pageNum, CHILD_LIMIT, Sort.by(Sort.Direction.DESC, "updateTime"));
            Page<ChildInfo> childInfoPage = childInfoRepository.findAll(pageable);
            // 对每个孩子执行英语评级更新，第二个参数为true表示记录操作日志
            childInfoPage.stream().forEach(childInfo -> updateChildEnglishLevel.accept(childInfo, Boolean.TRUE));
        }

        log.info("执行分布式定时任务...end...");
    }

    /**
     * 多维度评级合并方法
     * <p>
     * 对原评级和新评级进行逐维度比较，每个维度取较高的分数
     * 确保评级只会保持不变或提升，不会倒退
     *
     * @param originalRatingJson 原评级JSON字符串
     * @param newRatingJson      新评级JSON字符串
     * @return 合并后的评级JSON字符串
     * @throws RuntimeException 如果JSON解析失败
     */
    public static String mergeRatingsByDimension(String originalRatingJson, String newRatingJson) {
        try {
            // 输入验证
            if (originalRatingJson == null || originalRatingJson.trim().isEmpty()) {
                log.warn("mergeRatingsByDimension 原评级为空，直接返回新评级");
                return newRatingJson;
            }

            if (newRatingJson == null || newRatingJson.trim().isEmpty()) {
                log.warn("mergeRatingsByDimension 新评级为空，保持原评级");
                return originalRatingJson;
            }

            // 使用实体类解析评级数据
            EnglishRating originalRating = DefaultValues.fromJsonString(originalRatingJson);
            EnglishRating newRating = DefaultValues.fromJsonString(newRatingJson);

            // 进行多维度合并
            EnglishRating mergedRating = originalRating.mergeWithHigherScores(newRating);

            // 记录合并过程的详细日志
            log.info("维度比较 - 综合评级: {} -> {} = {}",
                    originalRating.getTotalRank(), newRating.getTotalRank(), mergedRating.getTotalRank());
            log.info("维度比较 - 词汇量: {} -> {} = {}",
                    originalRating.getWordRank(), newRating.getWordRank(), mergedRating.getWordRank());
            log.info("维度比较 - 语法: {} -> {} = {}",
                    originalRating.getSentenceRank(), newRating.getSentenceRank(), mergedRating.getSentenceRank());
            log.info("维度比较 - 发音: {} -> {} = {}",
                    originalRating.getVerbRank(), newRating.getVerbRank(), mergedRating.getVerbRank());

            // 计算总分用于日志
            float originalTotal = originalRating.getTotalScore();
            float newTotal = newRating.getTotalScore();
            float mergedTotal = mergedRating.getTotalScore();

            log.info("多维度评级合并完成 - 原评级总分:{}, 新评级总分:{}, 合并后总分:{}",
                    originalTotal, newTotal, mergedTotal);

            // 将合并后的评级转换为JSON字符串
            return DefaultValues.toJsonString(mergedRating);

        } catch (Exception e) {
            log.error("多维度评级合并时出错，原评级: {}, 新评级: {}, 错误: {}",
                    originalRatingJson, newRatingJson, e.getMessage());
            throw new RuntimeException("多维度评级合并失败", e);
        }
    }

    /**
     * 比较两个评级JSON的总分数
     *
     * @param ratingJson1 第一个评级JSON字符串
     * @param ratingJson2 第二个评级JSON字符串
     * @return 如果第一个评级总分大于等于第二个评级总分返回true，否则返回false
     */
    public static boolean compareRatingScores(String ratingJson1, String ratingJson2) {
        try {
            EnglishRating rating1 = DefaultValues.fromJsonString(ratingJson1);
            EnglishRating rating2 = DefaultValues.fromJsonString(ratingJson2);

            float totalScore1 = rating1.getTotalScore();
            float totalScore2 = rating2.getTotalScore();

            log.info("评级分数比较 - 评级1总分:{}, 评级2总分:{}", totalScore1, totalScore2);

            return totalScore1 >= totalScore2;
        } catch (Exception e) {
            log.error("比较评级分数时出错:{}", e.getMessage());
            // 如果解析出错，默认返回false，使用新评级
            return false;
        }
    }

    /**
     * 核心英语评级更新逻辑
     * <p>
     * 业务流程：
     * 1. 获取孩子的历史聊天记录（最多200条）
     * 2. 调用Dify AI进行英语水平评级
     * 3. 验证新评级的有效性，如果无效则跳过后续逻辑
     * 4. 多维度比较新旧评级，每个维度取较高分数进行合并
     * 5. 调用Dify AI生成孩子的综合档案
     * 6. 更新数据库中的评级和档案信息
     * 7. 可选记录操作日志
     * <p>
     * 评级合并规则：
     * - 如果原评级不存在：直接使用新评级
     * - 如果原评级存在：对每个维度进行比较
     * - 词汇量：取 max(原词汇量分数, 新词汇量分数)
     * - 语法：取 max(原语法分数, 新语法分数)
     * - 发音：取 max(原发音分数, 新发音分数)
     * - 其他维度：同样取较高分数
     * - 确保每个维度的评级只会保持不变或提升，不会倒退
     * <p>
     * 安全保护机制：
     * - 如果新评级获取失败或无效，跳过评级更新，保持原评级不变
     * - 如果档案生成失败，不影响评级更新，但会记录错误日志
     *
     * @param childInfo 孩子信息对象
     * @param updateLog 是否记录操作日志（定时任务时为true，手动触发时为false）
     */
    public static BiConsumer<ChildInfo, Boolean> updateChildEnglishLevel = (childInfo, updateLog) -> {
        // 获取Spring容器中的Bean实例
        ChildInfoRepository childInfoRepository = BeanHelper.applicationContext.getBean(ChildInfoRepository.class);
        DifyMessageRepository difyMessageRepository = BeanHelper.applicationContext.getBean(DifyMessageRepository.class);
        EndUsersRepository endUsersRepository = BeanHelper.applicationContext.getBean(EndUsersRepository.class);
        OperationLogRepository operationLogRepository = BeanHelper.applicationContext.getBean(OperationLogRepository.class);
        DifyLLM llm = BeanHelper.applicationContext.getBean(DifyLLM.class);
        BeanHelper beanHelper = BeanHelper.applicationContext.getBean(BeanHelper.class);

        try {
            UUID appId = UUID.fromString("9a1615b2-cb38-4792-8356-392902b65b5a");
            // 步骤1: 根据孩子ID获取所有相关的用户会话
            List<EndUsers> endUsers = endUsersRepository.findAllBySessionIdAndAppId(String.valueOf(childInfo.getId()), appId, USERS_PAGE);

            // 步骤2: 提取所有用户会话的ID列表
            List<UUID> endUserIdList = endUsers.stream().map(EndUsers::getId).collect(Collectors.toList());

            // 步骤3: 查找用户过去的历史聊天记录
            // 9a1615b2-cb38-4792-8356-392902b65b5a 是特定的应用ID，用于过滤特定应用的消息
            List<DifyMessage> difyMessageList = difyMessageRepository.findAllByFromEndUserIdList(
                    endUserIdList,
                    appId,
                    MESSAGE_PAGE
            );

            // 步骤4: 检查是否有足够的聊天记录进行分析
            if (difyMessageList == null || difyMessageList.size() <= 0) {
                log.info("updateChildEnglishLevel 孩子:{} 没有聊天记录，跳过评级更新", childInfo.getId());
                return;
            }

            // 步骤5: 英语评级处理
            String originalLevel = childInfo.getEnglishLevel(); // 保存原始评级用于日志记录和比较

            // 将所有聊天记录的问题部分拼接成一个字符串，用于AI分析
            String chatQueries = difyMessageList.stream()
                    .map(DifyMessage::getQuery)
                    .collect(Collectors.joining(" "));

            // 调用Dify AI进行英语评级分析
            // 使用专门的评级API密钥，不保持对话上下文
            String resp = llm.chatWithoutConversation(
                    chatQueries,
                    String.valueOf(childInfo.getId()),
                    null,
                    beanHelper.getRankApiKey()
            );

            // 验证AI响应是否有效
            if (resp == null || resp.trim().isEmpty()) {
                log.warn("updateChildEnglishLevel 孩子:{} AI评级响应为空，跳过评级更新，保持原评级", childInfo.getId());
                return;
            }

            // 从AI响应中提取结构化的评级信息并转换为JSON格式
            String newEnglishLevel;
            try {
                newEnglishLevel = extractRatingsAsJson(resp);

                // 验证新评级是否有效（不为空且包含有效的评级数据）
                if (newEnglishLevel == null || newEnglishLevel.trim().isEmpty() || "{}".equals(newEnglishLevel.trim())) {
                    log.warn("updateChildEnglishLevel 孩子:{} 新评级提取失败或为空，跳过评级更新，保持原评级。AI响应:{}",
                            childInfo.getId(), resp);
                    return;
                }

                // 进一步验证新评级的有效性
                EnglishRating newRating = DefaultValues.fromJsonString(newEnglishLevel);
                if (newRating == null || newRating.isEmpty()) {
                    log.warn("updateChildEnglishLevel 孩子:{} 新评级解析后无效，跳过评级更新，保持原评级。AI响应:{}",
                            childInfo.getId(), resp);
                    return;
                }

            } catch (Exception e) {
                log.error("updateChildEnglishLevel 孩子:{} 新评级提取或解析失败，跳过评级更新，保持原评级。错误:{}, AI响应:{}",
                        childInfo.getId(), e.getMessage(), resp);
                return;
            }

            // 步骤5.1: 比较新旧评级分数，决定是否更新评级
            String finalEnglishLevel = newEnglishLevel;
            boolean shouldUpdateRating = true;

            if (originalLevel != null && !originalLevel.trim().isEmpty()) {
                try {
                    // 如果原评级存在，进行多维度比较合并
                    finalEnglishLevel = mergeRatingsByDimension(originalLevel, newEnglishLevel);

                    // 检查合并后的评级是否与原评级相同
                    shouldUpdateRating = !finalEnglishLevel.equals(originalLevel);

                    if (shouldUpdateRating) {
                        log.info("updateChildEnglishLevel 孩子:{} 多维度比较后有更新", childInfo.getId());
                    } else {
                        log.info("updateChildEnglishLevel 孩子:{} 多维度比较后无变化，保持原评级", childInfo.getId());
                    }
                } catch (Exception e) {
                    log.error("updateChildEnglishLevel 孩子:{} 评级合并失败，跳过评级更新，保持原评级。错误:{}",
                            childInfo.getId(), e.getMessage());
                    return;
                }
            } else {
                // 如果原评级不存在，直接使用新评级
                log.info("updateChildEnglishLevel 孩子:{} 原评级不存在，使用新评级", childInfo.getId());
            }

            log.info("updateChildEnglishLevel 孩子:{} 原评级:{}, 新评级：{}, 最终评级:{}, 是否更新:{}, difyResult:{}",
                    childInfo.getId(), originalLevel, newEnglishLevel, finalEnglishLevel, shouldUpdateRating, resp);

            // 更新孩子的英语评级
            childInfo.setEnglishLevel(finalEnglishLevel);

            // 步骤6: 生成孩子的综合档案
            String originalArchive = childInfo.getArchive(); // 保存原始档案用于日志记录
            String newArchive = originalArchive; // 默认保持原档案

            try {
                // 将聊天记录格式化为问答对的形式，用于档案生成
                String archiveInput = difyMessageList.stream()
                        .map(difyMessage -> "q:" + difyMessage.getQuery() + ",a:" + difyMessage.getAnswer())
                        .collect(Collectors.joining(";"));

                // 调用Dify AI生成孩子的综合档案
                // 使用专门的档案生成API密钥
                String archiveResp = llm.chatWithoutConversation(
                        archiveInput,
                        String.valueOf(childInfo.getId()),
                        null,
                        beanHelper.getArchiveApiKey()
                );

                // 验证档案生成结果
                if (archiveResp != null && !archiveResp.trim().isEmpty()) {
                    newArchive = archiveResp;
                    log.info("updateChildEnglishLevel 孩子:{} 档案生成成功", childInfo.getId());
                } else {
                    log.warn("updateChildEnglishLevel 孩子:{} 档案生成响应为空，保持原档案", childInfo.getId());
                }

            } catch (Exception e) {
                log.error("updateChildEnglishLevel 孩子:{} 档案生成失败，保持原档案。错误:{}",
                        childInfo.getId(), e.getMessage());
                // 档案生成失败不影响评级更新，继续执行
            }

            // 更新孩子的档案信息
            childInfo.setArchive(newArchive);

            // 步骤7: 保存更新后的孩子信息到数据库
            childInfoRepository.save(childInfo);

            // 步骤8: 记录操作日志（仅在定时任务时记录）
            if (updateLog) {
                try {
                    // 记录英语评级更新日志
                    OperationLog operationLog = OperationLog.builder()
                            .operateType(OperationLogTypeEnum.CHILD_ENGLISH_LEVEL_UPDATE.getCode())
                            .childId(childInfo.getId())
                            .beforeValue(originalLevel)
                            .afterValue(finalEnglishLevel)
                            .build();
                    operationLogRepository.save(operationLog);

                    // 记录档案更新日志
                    operationLog = OperationLog.builder()
                            .operateType(OperationLogTypeEnum.CHILD_ARCHIVE_UPDATE.getCode())
                            .childId(childInfo.getId())
                            .beforeValue(originalArchive)
                            .afterValue(newArchive)
                            .build();
                    operationLogRepository.save(operationLog);
                } catch (Exception e) {
                    log.error("updateChildEnglishLevel 孩子:{} 操作日志记录失败。错误:{}",
                            childInfo.getId(), e.getMessage());
                    // 日志记录失败不影响主要业务逻辑
                }
            }

        } catch (Exception e) {
            log.error("updateChildEnglishLevel 计算孩子:{}评级出错:{}", childInfo.getId(), e.getMessage());
            // 发生异常时不更新任何数据，保持原有状态
        }
    };

    /**
     * 根据孩子ID触发英语评级更新的入口方法
     * 主要用于手动触发单个孩子的评级更新
     *
     * @param id 孩子的ID字符串
     */
    public static Consumer<String> updateChildEnglishLevelById = id -> {
        ChildInfoRepository childInfoRepository = BeanHelper.applicationContext.getBean(ChildInfoRepository.class);

        // 根据ID查找孩子信息
        Optional<ChildInfo> childInfo = childInfoRepository.findById(Long.valueOf(id));
        if (childInfo.isEmpty()) {
            log.info("updateChildEnglishLevelById child not exist,id:{}", id);
            return;
        }

        // 调用核心评级逻辑，不记录操作日志（手动触发）
        updateChildEnglishLevel.accept(childInfo.get(), Boolean.FALSE);
    };

    /**
     * 从AI响应文本中提取综合评级数字
     * 用于解析特定格式的评级响应
     *
     * @param input AI响应的原始文本
     * @return 提取出的综合评级数字
     * @throws IllegalArgumentException 如果未找到综合评级
     */
    public static int extractOverallRating(String input) {
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("综合评级：(\\d+)");
        java.util.regex.Matcher matcher = pattern.matcher(input);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        throw new IllegalArgumentException("未找到综合评级");
    }

    /**
     * 从AI响应文本中提取各项评级并转换为JSON格式
     * <p>
     * 解析格式示例：
     * "词汇量：3"
     * "语法：4"
     * "发音：2"
     * <p>
     * 转换为JSON：
     * {"词汇量": 3, "语法": 4, "发音": 2}
     *
     * @param input AI响应的原始文本，包含多个"项目：数字"格式的评级
     * @return JSON格式的评级字符串，如果解析失败返回null
     */
    public static String extractRatingsAsJson(String input) {
        try {
            if (input == null || input.trim().isEmpty()) {
                log.warn("extractRatingsAsJson 输入为空");
                return null;
            }

            Map<String, Float> ratings = new HashMap<>();

            // 使用正则表达式匹配"项目：数字"的模式，支持小数
            Pattern pattern = Pattern.compile("(.*?)：(\\d+(?:\\.\\d+)?)");
            Matcher matcher = pattern.matcher(input);

            // 提取所有匹配的评级项目和分数
            while (matcher.find()) {
                String key = matcher.group(1).trim();    // 评级项目名称
                float value = Float.parseFloat(matcher.group(2)); // 评级分数
                ratings.put(key, value);
            }

            // 如果没有提取到任何评级数据，返回null
            if (ratings.isEmpty()) {
                log.warn("extractRatingsAsJson 未能从输入中提取到任何评级数据: {}", input);
                return null;
            }

            // 将Map转换为JSON字符串
            return new ObjectMapper().writeValueAsString(ratings);

        } catch (Exception e) {
            log.error("extractRatingsAsJson JSON转换失败，输入: {}, 错误: {}", input, e.getMessage());
            return null;
        }
    }
}