package fun.myia.pal.server.config;

import lombok.Getter;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

/**
 * Spring Bean 辅助工具类
 * 
 * 主要功能：
 * 1. 提供静态方式访问Spring应用上下文
 * 2. 管理Dify AI服务的API密钥配置
 * 3. 支持在非Spring管理的类中获取Bean实例
 */
@Component
@Configuration
public class BeanHelper implements ApplicationContextAware {

    /**
     * 静态的Spring应用上下文引用
     * 用于在非Spring管理的类中获取Bean实例
     */
    public static ApplicationContext applicationContext;

    /**
     * Dify AI 英语评级服务的API密钥
     * 
     * 用途：
     * - 调用专门的英语评级AI应用
     * - 分析孩子的聊天记录并生成英语水平评估
     * - 返回结构化的评级数据（词汇量、语法、发音等）
     * 
     * 配置路径：custom.llm.dify.rankApiKey
     * 当前值：app-zBpimZQ8vtVVkWdPFUtmMn8s
     */
    @Getter
    @Value("${custom.llm.dify.rankApiKey}")
    public String rankApiKey;

    /**
     * Dify AI 档案生成服务的API密钥
     * 
     * 用途：
     * - 调用专门的档案生成AI应用
     * - 基于孩子的问答历史生成综合档案
     * - 提供个性化的学习建议和能力评估
     * 
     * 配置路径：custom.llm.dify.archiveApiKey
     * 当前值：app-9wNGzHGquwYmovtLwhkCxC3w
     */
    @Getter
    @Value("${custom.llm.dify.archiveApiKey}")
    public String archiveApiKey;

    /**
     * 实现ApplicationContextAware接口的方法
     * Spring容器启动时会自动调用此方法，注入ApplicationContext
     * 
     * @param applicationContext Spring应用上下文
     * @throws BeansException 如果设置过程中发生错误
     */
    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        BeanHelper.applicationContext = applicationContext;
    }
}
