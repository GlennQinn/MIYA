package fun.myia.pal.server.constant;

import lombok.Getter;

/**
 * 操作日志类型枚举
 * 
 * 用于记录系统中各种重要操作的日志类型
 * 主要用于英语评级系统的操作追踪和审计
 */
public enum OperationLogTypeEnum {
    
    /**
     * 孩子英语评级更新日志
     * 
     * 记录场景：
     * - 定时任务批量更新孩子英语评级时
     * - 系统分析孩子聊天记录后更新评级
     * 
     * 记录内容：
     * - beforeValue: 更新前的英语评级JSON字符串
     * - afterValue: 更新后的英语评级JSON字符串
     * - childId: 对应的孩子ID
     * 
     * 用途：
     * - 追踪孩子英语水平的变化历史
     * - 分析评级算法的效果
     * - 提供数据回滚的依据
     */
    CHILD_ENGLISH_LEVEL_UPDATE("child_english_level_update"),
    
    /**
     * 孩子档案更新日志
     * 
     * 记录场景：
     * - AI生成或更新孩子的综合学习档案时
     * - 系统基于问答历史重新生成档案
     * 
     * 记录内容：
     * - beforeValue: 更新前的档案内容
     * - afterValue: 更新后的档案内容  
     * - childId: 对应的孩子ID
     * 
     * 用途：
     * - 记录孩子学习档案的演变过程
     * - 分析AI档案生成的质量
     * - 支持档案内容的版本管理
     */
    CHILD_ARCHIVE_UPDATE("child_archive_update");

    @Getter
    private final String code;

    OperationLogTypeEnum(String code) {
        this.code = code;
    }
}
