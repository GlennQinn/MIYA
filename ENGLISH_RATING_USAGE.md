# 英语评级系统使用指南

## 概述

本文档介绍如何使用新的 `EnglishRating` 实体类来处理孩子的英语水平评级数据。新的实体类提供了类型安全、易于维护的方式来处理评级信息。

## JSON 结构

标准的英语评级 JSON 结构如下：

```json
{
  "total_rank": 3.5,
  "adj_rank": 2.8,
  "nounce_rank": 3.2,
  "sentence_rank": 3.0,
  "word_rank": 4.1,
  "interest_rank": 3.7,
  "verb_rank": 3.3
}
```

### 字段说明

- `total_rank`: 综合评级
- `adj_rank`: 形容词掌握程度
- `nounce_rank`: 名词掌握程度
- `sentence_rank`: 句子构造能力
- `word_rank`: 词汇量水平
- `interest_rank`: 学习兴趣度
- `verb_rank`: 动词掌握程度

## 使用示例

### 1. 创建评级对象

```java
// 使用 Builder 模式创建
EnglishRating rating = EnglishRating.builder()
    .totalRank(3.5f)
    .adjRank(2.8f)
    .nounceRank(3.2f)
    .sentenceRank(3.0f)
    .wordRank(4.1f)
    .interestRank(3.7f)
    .verbRank(3.3f)
    .build();

// 创建默认评级（所有维度都为1.0）
EnglishRating defaultRating = EnglishRating.createDefault();
```

### 2. JSON 转换

```java
// 从 JSON 字符串解析
String jsonString = "{\"total_rank\":3.5,\"word_rank\":4.1}";
EnglishRating rating = DefaultValues.fromJsonString(jsonString);

// 转换为 JSON 字符串
String json = DefaultValues.toJsonString(rating);
```

### 3. 评级验证

```java
EnglishRating rating = // ... 获取评级对象

// 检查评级是否有效（所有维度都不为null且大于0）
if (rating.isValid()) {
    System.out.println("评级有效");
}

// 检查评级是否为空
if (rating.isEmpty()) {
    System.out.println("评级为空");
}

// 计算总分
float totalScore = rating.getTotalScore();
```

### 4. 评级合并

```java
EnglishRating originalRating = // ... 原评级
EnglishRating newRating = // ... 新评级

// 合并评级，每个维度取较高分数
EnglishRating mergedRating = originalRating.mergeWithHigherScores(newRating);
```

### 5. 在服务中使用

```java
public class ChildInfoService {
    
    public void updateChildRating(Long childId, String newRatingJson) {
        // 获取孩子信息
        ChildInfo child = childInfoRepository.findById(childId).orElse(null);
        if (child == null) return;
        
        // 解析新评级
        EnglishRating newRating = DefaultValues.fromJsonString(newRatingJson);
        if (newRating == null || newRating.isEmpty()) {
            log.warn("新评级无效，跳过更新");
            return;
        }
        
        // 获取原评级
        EnglishRating originalRating = DefaultValues.fromJsonString(child.getEnglishLevel());
        
        // 合并评级
        EnglishRating finalRating = originalRating.mergeWithHigherScores(newRating);
        
        // 更新数据库
        child.setEnglishLevel(DefaultValues.toJsonString(finalRating));
        childInfoRepository.save(child);
    }
}
```

## 安全保护机制

### 1. 新评级验证失败时的处理

```java
// 在 DailyTask.updateChildEnglishLevel 中的保护逻辑
try {
    String newEnglishLevel = extractRatingsAsJson(aiResponse);
    
    // 验证新评级是否有效
    if (newEnglishLevel == null || newEnglishLevel.trim().isEmpty()) {
        log.warn("新评级提取失败，跳过评级更新，保持原评级");
        return; // 跳过后续逻辑，不更新数据库
    }
    
    // 进一步验证评级对象
    EnglishRating newRating = DefaultValues.fromJsonString(newEnglishLevel);
    if (newRating == null || newRating.isEmpty()) {
        log.warn("新评级解析后无效，跳过评级更新，保持原评级");
        return; // 跳过后续逻辑
    }
    
    // 继续处理有效的评级...
    
} catch (Exception e) {
    log.error("评级处理失败，保持原评级不变: {}", e.getMessage());
    return; // 异常时跳过更新
}
```

### 2. 错误处理最佳实践

- **AI 响应为空**: 跳过评级更新，保持原评级
- **JSON 解析失败**: 跳过评级更新，记录错误日志
- **评级数据无效**: 跳过评级更新，使用默认评级
- **数据库操作失败**: 回滚事务，保持数据一致性

## 测试示例

```java
@Test
void testRatingMerge() {
    // 原评级
    EnglishRating original = EnglishRating.builder()
        .totalRank(3.0f)
        .wordRank(2.5f)
        .sentenceRank(4.0f)
        .build();
    
    // 新评级
    EnglishRating newRating = EnglishRating.builder()
        .totalRank(2.5f)
        .wordRank(4.0f)
        .verbRank(3.5f)
        .build();
    
    // 合并
    EnglishRating merged = original.mergeWithHigherScores(newRating);
    
    // 验证结果
    assertEquals(3.0f, merged.getTotalRank()); // max(3.0, 2.5)
    assertEquals(4.0f, merged.getWordRank());  // max(2.5, 4.0)
    assertEquals(4.0f, merged.getSentenceRank()); // 4.0 (新评级中为null)
    assertEquals(3.5f, merged.getVerbRank());  // 3.5 (原评级中为null)
}
```

## 迁移指南

### 从 Map 迁移到 EnglishRating

**之前的代码:**
```java
Map<String, Integer> ratings = objectMapper.readValue(json, Map.class);
int totalScore = ratings.values().stream().mapToInt(Integer::intValue).sum();
```

**新的代码:**
```java
EnglishRating rating = DefaultValues.fromJsonString(json);
float totalScore = rating.getTotalScore();
```

### 主要改进

1. **类型安全**: 编译时检查字段名和类型
2. **代码可读性**: 明确的字段名和方法名
3. **功能丰富**: 内置验证、合并、计算等方法
4. **错误处理**: 优雅的异常处理和默认值
5. **测试友好**: 易于创建测试数据和验证结果

## 注意事项

1. **浮点数精度**: 使用 `Float` 类型支持小数评级
2. **null 值处理**: 所有字段都可以为 null，需要适当处理
3. **JSON 兼容性**: 保持与现有 JSON 格式的兼容性
4. **性能考虑**: 避免频繁的 JSON 序列化/反序列化
5. **日志记录**: 重要操作都有详细的日志记录 