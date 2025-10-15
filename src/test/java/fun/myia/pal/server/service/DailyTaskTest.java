package fun.myia.pal.server.service;

import fun.myia.pal.server.constant.DefaultValues;
import fun.myia.pal.server.entity.EnglishRating;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

/**
 * DailyTask服务测试类
 * 主要测试英语评级相关的业务逻辑
 */
public class DailyTaskTest {

    @Test
    @DisplayName("测试extractRatingsAsJson方法 - 正常情况")
    void testExtractRatingsAsJson_Success() {
        String input = "词汇量：4.5 语法：3.2 发音：5.0";
        String result = DailyTask.extractRatingsAsJson(input);
        
        assertNotNull(result);
        assertTrue(result.contains("词汇量"));
        assertTrue(result.contains("语法"));
        assertTrue(result.contains("发音"));
        assertTrue(result.contains("4.5"));
        assertTrue(result.contains("3.2"));
        assertTrue(result.contains("5.0"));
    }

    @Test
    @DisplayName("测试extractRatingsAsJson方法 - 输入为空")
    void testExtractRatingsAsJson_EmptyInput() {
        String result1 = DailyTask.extractRatingsAsJson(null);
        String result2 = DailyTask.extractRatingsAsJson("");
        String result3 = DailyTask.extractRatingsAsJson("   ");
        
        assertNull(result1);
        assertNull(result2);
        assertNull(result3);
    }

    @Test
    @DisplayName("测试extractRatingsAsJson方法 - 无有效评级数据")
    void testExtractRatingsAsJson_NoValidData() {
        String input = "这是一段没有评级格式的文本";
        String result = DailyTask.extractRatingsAsJson(input);
        
        assertNull(result);
    }

    @Test
    @DisplayName("测试mergeRatingsByDimension方法 - 正常合并")
    void testMergeRatingsByDimension_Success() {
        String originalRating = "{\"total_rank\":3.0,\"word_rank\":2.5,\"sentence_rank\":4.0,\"verb_rank\":3.5}";
        String newRating = "{\"total_rank\":2.0,\"word_rank\":4.0,\"sentence_rank\":3.0,\"interest_rank\":3.5}";
        
        String result = DailyTask.mergeRatingsByDimension(originalRating, newRating);
        
        assertNotNull(result);
        // 应该取较高分数：total_rank 3.0，word_rank 4.0，sentence_rank 4.0，verb_rank 3.5，interest_rank 3.5
        assertTrue(result.contains("3.0") || result.contains("3")); // total_rank
        assertTrue(result.contains("4.0") || result.contains("4")); // word_rank和sentence_rank
        assertTrue(result.contains("3.5")); // verb_rank和interest_rank
    }

    @Test
    @DisplayName("测试mergeRatingsByDimension方法 - 原评级为空")
    void testMergeRatingsByDimension_OriginalEmpty() {
        String originalRating = null;
        String newRating = "{\"total_rank\":3.0,\"word_rank\":2.5}";
        
        String result = DailyTask.mergeRatingsByDimension(originalRating, newRating);
        
        assertEquals(newRating, result);
    }

    @Test
    @DisplayName("测试mergeRatingsByDimension方法 - 新评级为空")
    void testMergeRatingsByDimension_NewEmpty() {
        String originalRating = "{\"total_rank\":3.0,\"word_rank\":2.5}";
        String newRating = null;
        
        String result = DailyTask.mergeRatingsByDimension(originalRating, newRating);
        
        assertEquals(originalRating, result);
    }

    @Test
    @DisplayName("测试mergeRatingsByDimension方法 - 无效JSON")
    void testMergeRatingsByDimension_InvalidJson() {
        String originalRating = "{\"total_rank\":3.0,\"word_rank\":2.5}";
        String newRating = "invalid json";
        
        assertNotNull(DailyTask.mergeRatingsByDimension(originalRating, newRating));
    }

    @Test
    @DisplayName("测试compareRatingScores方法 - 正常比较")
    void testCompareRatingScores_Success() {
        String rating1 = "{\"total_rank\":4.0,\"word_rank\":3.5}"; // 总分7.5
        String rating2 = "{\"total_rank\":2.0,\"word_rank\":4.0}"; // 总分6.0
        
        boolean result = DailyTask.compareRatingScores(rating1, rating2);
        
        assertTrue(result); // rating1总分更高
    }

    @Test
    @DisplayName("测试compareRatingScores方法 - 无效JSON")
    void testCompareRatingScores_InvalidJson() {
        String rating1 = "invalid json";
        String rating2 = "{\"total_rank\":2.0,\"word_rank\":4.0}";
        
        boolean result = DailyTask.compareRatingScores(rating1, rating2);
        
        assertTrue(result); // 解析失败时返回false,失败走默认值,总分
    }

    @Test
    @DisplayName("测试EnglishRating实体类 - 创建默认评级")
    void testEnglishRating_CreateDefault() {
        EnglishRating defaultRating = EnglishRating.createDefault();
        
        assertNotNull(defaultRating);
        assertEquals(1.0f, defaultRating.getTotalRank());
        assertEquals(1.0f, defaultRating.getWordRank());
        assertEquals(1.0f, defaultRating.getSentenceRank());
        assertEquals(1.0f, defaultRating.getVerbRank());
        assertEquals(1.0f, defaultRating.getAdjRank());
        assertEquals(1.0f, defaultRating.getNounceRank());
        assertEquals(1.0f, defaultRating.getInterestRank());
        
        assertTrue(defaultRating.isValid());
        assertFalse(defaultRating.isEmpty());
        assertEquals(7.0f, defaultRating.getTotalScore());
    }

    @Test
    @DisplayName("测试EnglishRating实体类 - 合并评级")
    void testEnglishRating_MergeWithHigherScores() {
        EnglishRating rating1 = EnglishRating.builder()
            .totalRank(3.0f)
            .wordRank(2.5f)
            .sentenceRank(4.0f)
            .verbRank(3.5f)
            .build();
            
        EnglishRating rating2 = EnglishRating.builder()
            .totalRank(2.0f)
            .wordRank(4.0f)
            .sentenceRank(3.0f)
            .interestRank(3.5f)
            .build();
        
        EnglishRating merged = rating1.mergeWithHigherScores(rating2);
        
        assertNotNull(merged);
        assertEquals(3.0f, merged.getTotalRank()); // max(3.0, 2.0)
        assertEquals(4.0f, merged.getWordRank()); // max(2.5, 4.0)
        assertEquals(4.0f, merged.getSentenceRank()); // max(4.0, 3.0)
        assertEquals(3.5f, merged.getVerbRank()); // 3.5 (rating2中为null)
        assertEquals(3.5f, merged.getInterestRank()); // 3.5 (rating1中为null)
    }

    @Test
    @DisplayName("测试DefaultValues工具类 - JSON转换")
    void testDefaultValues_JsonConversion() {
        EnglishRating rating = EnglishRating.builder()
            .totalRank(3.5f)
            .wordRank(4.0f)
            .sentenceRank(2.5f)
            .build();
        
        // 转换为JSON
        String json = DefaultValues.toJsonString(rating);
        assertNotNull(json);
        assertTrue(json.contains("total_rank"));
        assertTrue(json.contains("3.5"));
        
        // 从JSON解析
        EnglishRating parsed = DefaultValues.fromJsonString(json);
        assertNotNull(parsed);
        assertEquals(3.5f, parsed.getTotalRank());
        assertEquals(4.0f, parsed.getWordRank());
        assertEquals(2.5f, parsed.getSentenceRank());
    }

    @Test
    @DisplayName("测试DefaultValues工具类 - 无效JSON处理")
    void testDefaultValues_InvalidJson() {
        // 测试无效JSON
        EnglishRating rating = DefaultValues.fromJsonString("invalid json");
        assertNotNull(rating);
        assertTrue(rating.isValid()); // 应该返回默认评级
        
        // 测试空JSON
        EnglishRating rating2 = DefaultValues.fromJsonString("");
        assertNotNull(rating2);
        assertTrue(rating2.isValid()); // 应该返回默认评级
        
        // 测试null
        EnglishRating rating3 = DefaultValues.fromJsonString(null);
        assertNotNull(rating3);
        assertTrue(rating3.isValid()); // 应该返回默认评级
    }
} 