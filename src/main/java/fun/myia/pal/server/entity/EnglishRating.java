package fun.myia.pal.server.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 英语评级实体类
 * 
 * 用于解析和处理孩子的英语水平评级数据
 * 每个维度的评级范围通常为1-5分
 * 
 * 评级维度说明：
 * - total_rank: 综合评级
 * - adj_rank: 形容词掌握程度
 * - nounce_rank: 名词掌握程度  
 * - sentence_rank: 句子构造能力
 * - word_rank: 词汇量水平
 * - interest_rank: 学习兴趣度
 * - verb_rank: 动词掌握程度
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnglishRating {
    
    /**
     * 综合评级
     */
    @JsonProperty("total_rank")
    private Float totalRank;
    
    /**
     * 形容词掌握程度
     */
    @JsonProperty("adj_rank")
    private Float adjRank;
    
    /**
     * 名词掌握程度
     */
    @JsonProperty("nounce_rank")
    private Float nounceRank;
    
    /**
     * 句子构造能力
     */
    @JsonProperty("sentence_rank")
    private Float sentenceRank;
    
    /**
     * 词汇量水平
     */
    @JsonProperty("word_rank")
    private Float wordRank;
    
    /**
     * 学习兴趣度
     */
    @JsonProperty("interest_rank")
    private Float interestRank;
    
    /**
     * 动词掌握程度
     */
    @JsonProperty("verb_rank")
    private Float verbRank;
    
    /**
     * 检查评级是否有效（所有维度都不为null且大于0）
     * 
     * @return 如果评级有效返回true，否则返回false
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isValid() {
        return
               adjRank != null && adjRank > 0 &&
               nounceRank != null && nounceRank > 0 &&
               sentenceRank != null && sentenceRank > 0 &&
               wordRank != null && wordRank > 0 &&
               interestRank != null && interestRank > 0 &&
               verbRank != null && verbRank > 0;
    }
    
    /**
     * 检查评级是否为空（所有维度都为null或0）
     * 
     * @return 如果评级为空返回true，否则返回false
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isEmpty() {
        return (totalRank == null || totalRank == 0) &&
               (adjRank == null || adjRank == 0) &&
               (nounceRank == null || nounceRank == 0) &&
               (sentenceRank == null || sentenceRank == 0) &&
               (wordRank == null || wordRank == 0) &&
               (interestRank == null || interestRank == 0) &&
               (verbRank == null || verbRank == 0);
    }
    
    /**
     * 计算总分
     * 
     * @return 所有维度评级的总和
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    public float getTotalScore() {
        float total = 0;
        if (totalRank != null) total += totalRank;
        if (adjRank != null) total += adjRank;
        if (nounceRank != null) total += nounceRank;
        if (sentenceRank != null) total += sentenceRank;
        if (wordRank != null) total += wordRank;
        if (interestRank != null) total += interestRank;
        if (verbRank != null) total += verbRank;
        return total;
    }
    
    /**
     * 与另一个评级进行多维度比较合并
     * 每个维度取较高的分数
     * 
     * @param other 另一个评级对象
     * @return 合并后的新评级对象
     */
    public EnglishRating mergeWithHigherScores(EnglishRating other) {
        if (other == null) {
            return this;
        }
        
        return EnglishRating.builder()
            .totalRank(maxFloat(this.totalRank, other.totalRank))
            .adjRank(maxFloat(this.adjRank, other.adjRank))
            .nounceRank(maxFloat(this.nounceRank, other.nounceRank))
            .sentenceRank(maxFloat(this.sentenceRank, other.sentenceRank))
            .wordRank(maxFloat(this.wordRank, other.wordRank))
            .interestRank(maxFloat(this.interestRank, other.interestRank))
            .verbRank(maxFloat(this.verbRank, other.verbRank))
            .build();
    }
    
    /**
     * 比较两个Float值，返回较大的一个
     * 如果其中一个为null，返回另一个
     * 
     * @param a 第一个值
     * @param b 第二个值
     * @return 较大的值
     */
    private Float maxFloat(Float a, Float b) {
        if (a == null) return b;
        if (b == null) return a;
        return Math.max(a, b);
    }
    
    /**
     * 创建默认评级（所有维度都为1.0）
     * 
     * @return 默认评级对象
     */
    public static EnglishRating createDefault() {
        return EnglishRating.builder()
            .totalRank(1.0f)
            .adjRank(1.0f)
            .nounceRank(1.0f)
            .sentenceRank(1.0f)
            .wordRank(1.0f)
            .interestRank(1.0f)
            .verbRank(1.0f)
            .build();
    }
} 