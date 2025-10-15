# 链路跟踪实现指南 - 极简版

## 🎯 概述

本项目采用**Spring Boot 3.x内置的Micrometer Tracing**实现链路跟踪，**零自定义代码**，完全依赖框架自动配置。

## 🚀 核心优势

✅ **零自定义代码** - 完全使用Spring Boot内置能力  
✅ **自动配置** - 添加依赖即可，无需额外配置  
✅ **原生性能** - 框架级别优化，性能最佳  
✅ **标准兼容** - 支持W3C TraceContext标准  
✅ **完整集成** - 自动集成HTTP、数据库、消息队列等  

## 🔧 实现方案

### 1. 依赖配置

在 `pom.xml` 中添加两个依赖即可：

```xml
<!-- Spring Boot Actuator (包含Micrometer Tracing支持) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>

<!-- Micrometer Tracing Bridge for OpenTelemetry -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-otel</artifactId>
</dependency>
```

### 2. 配置文件

在 `application.yaml` 中添加最少配置：

```yaml
# Micrometer Tracing 配置
management:
  tracing:
    enabled: true
    sampling:
      probability: 1.0  # 100% 采样率（生产环境建议降低）

# 日志格式包含TraceId和SpanId
logging:
  pattern:
    console: '%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level [%X{traceId:-},%X{spanId:-}] %logger{50} - %msg%n'
    file: '%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level [%X{traceId:-},%X{spanId:-}] %logger{50} - %msg%n'
```

### 3. 业务代码使用

**方式1：自动注入Tracer（推荐）**

```java
@RestController
public class ChatHistoryController {
    
    private final Tracer tracer;
    
    public ChatHistoryController(Tracer tracer) {
        this.tracer = tracer;
    }
    
    @GetMapping("/messages/{childId}")
    public ResponseEntity<List<DifyMessage>> getChatHistory(@PathVariable Long childId) {
        // 获取当前span并添加业务标签
        Span currentSpan = tracer.currentSpan();
        if (currentSpan != null) {
            currentSpan.tag("child.id", String.valueOf(childId));
            currentSpan.event("开始查询聊天记录");
        }
        
        // 业务逻辑...
        
        return ResponseEntity.ok(messages);
    }
}
```

**方式2：使用ObservationRegistry（更高级）**

```java
@Service
public class ChatHistoryService {
    
    private final ObservationRegistry observationRegistry;
    
    public ChatHistoryService(ObservationRegistry observationRegistry) {
        this.observationRegistry = observationRegistry;
    }
    
    public List<DifyMessage> getChatHistory(Long childId) {
        return Observation.createNotStarted("chat.history.query", observationRegistry)
            .lowCardinalityKeyValue("child.id", String.valueOf(childId))
            .observe(() -> {
                // 业务逻辑
                return doQuery(childId);
            });
    }
}
```

## 📊 实际运行效果

**日志格式**：
```
2025-06-21 10:35:25.544 [http-nio-8099-exec-1] INFO [68561a6db7566bd3bf8753b71567eba9,bf8753b71567eba9] ChatHistoryController - API调用：获取聊天记录
```

- `68561a6db7566bd3bf8753b71567eba9`：TraceId（链路标识）
- `bf8753b71567eba9`：SpanId（当前操作标识）

## 🎯 自动集成的组件

Spring Boot自动为以下组件启用链路跟踪：

| 组件 | 自动功能 |
|------|----------|
| **HTTP请求** | 自动创建根span，传播trace context |
| **RestTemplate/WebClient** | 自动传播trace context到下游服务 |
| **JPA/Hibernate** | 自动跟踪数据库操作 |
| **Redis** | 自动跟踪缓存操作 |
| **Kafka** | 自动跟踪消息发送和接收 |
| **定时任务** | 自动跟踪@Scheduled方法 |

## 🔍 前端集成（可选）

如果需要前端传递自定义TraceId，可以通过HTTP头传递：

```javascript
// 前端发送请求
fetch('/api/chat-history/messages/1', {
    headers: {
        'traceparent': '00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01'
    }
});
```

Spring Boot会自动识别W3C TraceContext格式的`traceparent`头。

## 🚀 性能优化

### 生产环境配置

```yaml
management:
  tracing:
    sampling:
      probability: 0.1  # 10% 采样率，减少性能开销
```

### 排除不需要跟踪的路径

```yaml
management:
  tracing:
    web:
      server:
        request:
          ignore-patterns: /actuator/**, /health, /metrics
```

## 🎉 总结

通过使用**Spring Boot 3.x内置的Micrometer Tracing**，我们实现了：

### ✅ 极简实现
- **2个依赖** - 只需添加actuator和tracing-bridge
- **最少配置** - 只需配置采样率和日志格式
- **零自定义代码** - 完全依赖框架自动配置

### ✅ 完整功能
- **自动TraceId/SpanId生成** - 框架自动处理
- **完整链路跟踪** - 从HTTP到数据库全链路覆盖
- **标准兼容** - 支持W3C TraceContext标准
- **性能优化** - 框架级别优化，性能最佳

### ✅ 生产就绪
- **可配置采样率** - 生产环境性能可控
- **标准日志格式** - 易于日志聚合和分析
- **自动上下文传播** - 微服务间自动传播trace context

这是一个**生产级别的零代码链路跟踪解决方案**，既满足了业务需求，又保持了代码的极简性。

## 📚 参考资料

- [Spring Boot Tracing官方文档](https://docs.spring.io/spring-boot/reference/actuator/tracing.html)
- [Micrometer Tracing官方文档](https://docs.micrometer.io/tracing/reference/)
- [OpenTelemetry官方文档](https://opentelemetry.io/docs/) 