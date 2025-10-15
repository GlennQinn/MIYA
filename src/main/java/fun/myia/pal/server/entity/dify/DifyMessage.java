package fun.myia.pal.server.entity.dify;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.UUID;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
@Table(name = "messages")
public class DifyMessage {

    @Id
    @Column(columnDefinition = "uuid")
    protected UUID id;

    @Column(name = "app_id",columnDefinition = "uuid")
    private UUID appId;
    @Column(columnDefinition = "uuid")
    private UUID conversationId;

    @Column(columnDefinition = "uuid")
    private UUID fromEndUserId;
    @Column(columnDefinition = "uuid")
    private UUID fromAccountId;
    @Column(columnDefinition = "uuid")
    private UUID workflowRunId;
    @Column(columnDefinition = "uuid")
    private UUID parentMessageId;

    // 字符串类型字段（VARCHAR/TEXT）
    private String modelProvider;
    private String modelId;
    private String overrideModelConfigs;
    private String query;
    private String answer;
    private String currency;
    private String fromSource;
    private String status;
    private String error;
    private String messageMetadata;
    private String invokeFrom;
//
//    // JSON 类型字段（使用 Jackson 的 JsonNode 处理）
//    @Column(columnDefinition = "JSON")
//    private String inputs;
//    @Column(columnDefinition = "JSON")
//    private String message;
//
//    // 数值类型字段
//    private Integer messageTokens;
//    private Integer answerTokens;
//    private BigDecimal messageUnitPrice;
//    private BigDecimal answerUnitPrice;
//    private BigDecimal totalPrice;
//    private Double providerResponseLatency;
//
//    // 布尔类型
//    private Boolean agentBased;
//
//    // 时间戳（无时区）
    private Date createdAt;
    private Date updatedAt;
//
//    // 其他配置字段
//    private BigDecimal messagePriceUnit;
//    private BigDecimal answerPriceUnit;

}
