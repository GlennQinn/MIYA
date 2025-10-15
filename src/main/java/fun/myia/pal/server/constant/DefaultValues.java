package fun.myia.pal.server.constant;

import com.fasterxml.jackson.databind.ObjectMapper;
import fun.myia.pal.server.entity.EnglishRating;

/**
 * 系统默认值常量类
 * 
 * 用于管理系统中各种默认值，确保一致性和易于维护
 */
public class DefaultValues {
    
    /**
     * 默认英语评级JSON字符串
     * 
     * 当孩子信息首次创建时使用的初始英语评级
     * 所有评级项目都设置为1级（最低级别）
     * 
     * 评级项目说明：
     * - total_rank: 综合评级
     * - adj_rank: 形容词掌握程度
     * - nounce_rank: 名词掌握程度  
     * - sentence_rank: 句子构造能力
     * - word_rank: 词汇量水平
     * - interest_rank: 学习兴趣度
     * - verb_rank: 动词掌握程度
     */
    public static final String DEFAULT_ENGLISH_LEVEL = "{"
        + "\"total_rank\": 1,"
        + "\"adj_rank\": 1,"
        + "\"nounce_rank\": 1,"
        + "\"sentence_rank\": 1,"
        + "\"word_rank\": 1,"
        + "\"interest_rank\": 1,"
        + "\"verb_rank\": 1"
        + "}";
    
    /**
     * 获取默认英语评级对象
     * 
     * @return 默认的英语评级实体对象
     */
    public static EnglishRating getDefaultEnglishRating() {
        return EnglishRating.createDefault();
    }
    
    /**
     * 将英语评级对象转换为JSON字符串
     * 
     * @param rating 英语评级对象
     * @return JSON字符串，如果转换失败返回默认JSON字符串
     */
    public static String toJsonString(EnglishRating rating) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            return objectMapper.writeValueAsString(rating);
        } catch (Exception e) {
            // 如果转换失败，返回默认JSON字符串
            return DEFAULT_ENGLISH_LEVEL;
        }
    }
    
    /**
     * 从JSON字符串解析英语评级对象
     * 
     * @param jsonString JSON字符串
     * @return 英语评级对象，如果解析失败返回默认评级对象
     */
    public static EnglishRating fromJsonString(String jsonString) {
        try {
            if (jsonString == null || jsonString.trim().isEmpty()) {
                return getDefaultEnglishRating();
            }
            
            ObjectMapper objectMapper = new ObjectMapper();
            EnglishRating rating = objectMapper.readValue(jsonString, EnglishRating.class);
            
            // 如果解析成功但对象为空或无效，返回默认评级
            if (rating == null || rating.isEmpty()) {
                return getDefaultEnglishRating();
            }
            
            return rating;
        } catch (Exception e) {
            // 如果解析失败，返回默认评级对象
            return getDefaultEnglishRating();
        }
    }
    
    /**
     * 私有构造函数，防止实例化
     */
    private DefaultValues() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
} 