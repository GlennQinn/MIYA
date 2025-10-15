package fun.myia.pal.server.entity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

/**
 * EnglishRating实体类测试
 * 验证英语评级实体的各种功能
 */
public class EnglishRatingTest {

    @Test
    @DisplayName("测试JSON序列化和反序列化")
    void testJsonSerialization() throws Exception {
        // 创建测试数据
        EnglishRating original = EnglishRating.builder()
            .totalRank(4.5f)
            .adjRank(3.2f)
            .nounceRank(4.0f)
            .sentenceRank(3.8f)
            .wordRank(4.2f)
            .interestRank(3.5f)
            .verbRank(3.9f)
            .build();

        ObjectMapper objectMapper = new ObjectMapper();
        
        // 序列化为JSON
        String json = objectMapper.writeValueAsString(original);
        assertNotNull(json);
        assertTrue(json.contains("total_rank"));
        assertTrue(json.contains("4.5"));
        
        // 从JSON反序列化
        EnglishRating deserialized = objectMapper.readValue(json, EnglishRating.class);
        assertNotNull(deserialized);
        assertEquals(original.getTotalRank(), deserialized.getTotalRank());
        assertEquals(original.getWordRank(), deserialized.getWordRank());
        assertEquals(original.getSentenceRank(), deserialized.getSentenceRank());
    }

    @Test
    @DisplayName("测试标准JSON格式解析")
    void testStandardJsonFormat() throws Exception {
        String json = """
            {
              "total_rank": 3.5,
              "adj_rank": 2.8,
              "nounce_rank": 3.2,
              "sentence_rank": 3.0,
              "word_rank": 4.1,
              "interest_rank": 3.7,
              "verb_rank": 3.3
            }
            """;

        ObjectMapper objectMapper = new ObjectMapper();
        EnglishRating rating = objectMapper.readValue(json, EnglishRating.class);
        
        assertNotNull(rating);
        assertEquals(3.5f, rating.getTotalRank());
        assertEquals(2.8f, rating.getAdjRank());
        assertEquals(3.2f, rating.getNounceRank());
        assertEquals(3.0f, rating.getSentenceRank());
        assertEquals(4.1f, rating.getWordRank());
        assertEquals(3.7f, rating.getInterestRank());
        assertEquals(3.3f, rating.getVerbRank());
        
        assertTrue(rating.isValid());
        assertFalse(rating.isEmpty());
    }

    @Test
    @DisplayName("测试评级有效性验证")
    void testValidation() {
        // 有效评级
        EnglishRating validRating = EnglishRating.builder()
            .totalRank(3.0f)
            .adjRank(2.5f)
            .nounceRank(3.5f)
            .sentenceRank(3.0f)
            .wordRank(4.0f)
            .interestRank(3.2f)
            .verbRank(2.8f)
            .build();
        
        assertTrue(validRating.isValid());
        assertFalse(validRating.isEmpty());

        // 无效评级（包含null值）
        EnglishRating invalidRating = EnglishRating.builder()
            .totalRank(3.0f)
            .adjRank(null) // null值
            .nounceRank(3.5f)
            .build();
        
        assertFalse(invalidRating.isValid());
        assertFalse(invalidRating.isEmpty());

        // 空评级
        EnglishRating emptyRating = new EnglishRating();
        assertFalse(emptyRating.isValid());
        assertTrue(emptyRating.isEmpty());
    }

    @Test
    @DisplayName("测试总分计算")
    void testTotalScoreCalculation() {
        EnglishRating rating = EnglishRating.builder()
            .totalRank(3.0f)
            .adjRank(2.5f)
            .nounceRank(3.5f)
            .sentenceRank(3.0f)
            .wordRank(4.0f)
            .interestRank(3.2f)
            .verbRank(2.8f)
            .build();
        
        float expectedTotal = 3.0f + 2.5f + 3.5f + 3.0f + 4.0f + 3.2f + 2.8f;
        assertEquals(expectedTotal, rating.getTotalScore(), 0.01f);
    }

    @Test
    @DisplayName("测试评级合并功能")
    void testMergeWithHigherScores() {
        EnglishRating rating1 = EnglishRating.builder()
            .totalRank(3.0f)
            .adjRank(2.5f)
            .wordRank(4.0f)
            .sentenceRank(3.5f)
            .build();

        EnglishRating rating2 = EnglishRating.builder()
            .totalRank(2.5f)
            .adjRank(3.0f)
            .wordRank(3.5f)
            .verbRank(4.2f)
            .interestRank(3.8f)
            .build();

        EnglishRating merged = rating1.mergeWithHigherScores(rating2);

        // 验证每个维度都取了较高的值
        assertEquals(3.0f, merged.getTotalRank()); // max(3.0, 2.5)
        assertEquals(3.0f, merged.getAdjRank()); // max(2.5, 3.0)
        assertEquals(4.0f, merged.getWordRank()); // max(4.0, 3.5)
        assertEquals(3.5f, merged.getSentenceRank()); // 3.5 (rating2中为null)
        assertEquals(4.2f, merged.getVerbRank()); // 4.2 (rating1中为null)
        assertEquals(3.8f, merged.getInterestRank()); // 3.8 (rating1中为null)
        assertNull(merged.getNounceRank()); // 两个评级中都为null
    }

    @Test
    @DisplayName("测试与null评级合并")
    void testMergeWithNull() {
        EnglishRating rating = EnglishRating.builder()
            .totalRank(3.0f)
            .wordRank(4.0f)
            .build();

        EnglishRating merged = rating.mergeWithHigherScores(null);
        
        // 与null合并应该返回原评级
        assertEquals(rating.getTotalRank(), merged.getTotalRank());
        assertEquals(rating.getWordRank(), merged.getWordRank());
    }

    @Test
    @DisplayName("测试默认评级创建")
    void testCreateDefault() {
        EnglishRating defaultRating = EnglishRating.createDefault();
        
        assertNotNull(defaultRating);
        assertEquals(1.0f, defaultRating.getTotalRank());
        assertEquals(1.0f, defaultRating.getAdjRank());
        assertEquals(1.0f, defaultRating.getNounceRank());
        assertEquals(1.0f, defaultRating.getSentenceRank());
        assertEquals(1.0f, defaultRating.getWordRank());
        assertEquals(1.0f, defaultRating.getInterestRank());
        assertEquals(1.0f, defaultRating.getVerbRank());
        
        assertTrue(defaultRating.isValid());
        assertFalse(defaultRating.isEmpty());
        assertEquals(7.0f, defaultRating.getTotalScore());
    }

    @Test
    @DisplayName("测试Builder模式")
    void testBuilderPattern() {
        EnglishRating rating = EnglishRating.builder()
            .totalRank(4.0f)
            .wordRank(3.5f)
            .sentenceRank(4.2f)
            .build();
        
        assertNotNull(rating);
        assertEquals(4.0f, rating.getTotalRank());
        assertEquals(3.5f, rating.getWordRank());
        assertEquals(4.2f, rating.getSentenceRank());
        
        // 未设置的字段应该为null
        assertNull(rating.getAdjRank());
        assertNull(rating.getNounceRank());
        assertNull(rating.getVerbRank());
        assertNull(rating.getInterestRank());
    }
} 