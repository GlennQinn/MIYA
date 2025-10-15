# 互动次数API文档

## 概述
新增了获取用户历史聊天记录总数的API接口，用于在小程序档案页面展示互动次数。

## API接口

### 获取聊天记录总数
- **接口路径**: `GET /api/chat-history/count/{childId}`
- **功能描述**: 获取指定孩子的历史聊天记录总数
- **参数说明**:
  - `childId` (Path): 孩子ID，必填
  - `appId` (Query): 应用ID，可选，默认使用 `9a1615b2-cb38-4792-8356-392902b65b5a`

### 请求示例
```http
GET /api/chat-history/count/123
GET /api/chat-history/count/123?appId=9a1615b2-cb38-4792-8356-392902b65b5a
```

### 响应格式
```json
// 成功响应 (HTTP 200)
42

// 错误响应 (HTTP 500)
{
  "error": "Internal Server Error"
}
```

## 实现逻辑

### 后端实现
1. **Service层** (`ChatHistoryService`)
   - 新增 `getChatHistoryCountByChildId(Long childId, UUID appId)` 方法
   - 根据childId查找所有相关的EndUsers会话
   - 统计这些会话的消息总数

2. **Repository层** (`DifyMessageRepository`)
   - 新增 `countByFromEndUserIdList` 方法
   - 使用JPA Query统计消息数量

3. **Controller层** (`ChatHistoryController`)
   - 新增 `/count/{childId}` 端点
   - 包含完整的错误处理和链路追踪

### 前端实现
1. **档案页面** (`profile.js`)
   - 新增 `loadInteractionCount()` 方法
   - 在页面加载时调用API获取互动次数
   - 更新页面显示的互动次数数据

2. **页面结构** (`profile.wxml`)
   - 将硬编码的"42次"改为动态数据 `{{overview.interactionCount}}次`

## 数据流程

```
小程序档案页面 
    ↓ 
调用 loadInteractionCount() 
    ↓ 
请求 /api/chat-history/count/{childId} 
    ↓ 
ChatHistoryController.getChatHistoryCountByChildId() 
    ↓ 
ChatHistoryService.getChatHistoryCountByChildId() 
    ↓ 
1. EndUsersRepository.findAllBySessionIdAndAppId() 
2. DifyMessageRepository.countByFromEndUserIdList() 
    ↓ 
返回聊天记录总数 
    ↓ 
更新页面显示
```

## 错误处理
- **无会话记录**: 返回0
- **网络错误**: 显示"0"并提示加载失败
- **服务器错误**: 返回HTTP 500状态码

## 性能考虑
- 使用COUNT查询而非查询所有记录，提高性能
- 添加了完整的日志记录和链路追踪
- 前端有加载状态和错误处理

## 测试用例
- 正常情况：有聊天记录时返回正确数量
- 边界情况：无会话记录时返回0
- 异常情况：数据库错误时正确处理

## 部署说明
1. 后端需要重新编译部署
2. 前端需要更新小程序代码
3. 确保数据库连接正常
4. 验证API接口可访问性 