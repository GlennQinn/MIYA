# 绘本封面功能说明

## 功能概述

本功能实现了绘本封面的自动生成和展示，主要特性包括：

1. **自动生成封面**：上传PDF绘本时自动提取第一页作为封面
2. **手动生成封面**：支持为已有PDF绘本手动生成封面
3. **封面展示**：在绘本列表和详情中展示封面图片
4. **封面管理**：支持封面URL的域名替换和状态管理

## 数据库变更

### 新增字段

在`storybook`表中新增了两个字段：

```sql
-- 封面URL字段
ALTER TABLE storybook ADD COLUMN cover_url VARCHAR(500) COMMENT '绘本封面URL(PDF第一页图片)';

-- 封面生成状态字段
ALTER TABLE storybook ADD COLUMN cover_generated TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已生成封面(0:未生成，1:已生成)';
```

## API接口

### 1. 绘本列表接口（已更新）

**接口**: `GET /storybook/list`

**新增返回字段**:
- `coverUrl`: 封面图片URL
- `coverGenerated`: 是否已生成封面

### 2. 绘本详情接口（已更新）

**接口**: `GET /storybook/{id}`

**新增返回字段**:
- `coverUrl`: 封面图片URL
- `coverGenerated`: 是否已生成封面

### 3. 手动生成封面接口

**接口**: `POST /storybook/{id}/generate-cover`

**参数**:
- `id`: 绘本ID（路径参数）
- `wxId`: 微信ID（查询参数）

**返回示例**:
```json
{
    "success": true,
    "message": "封面生成成功",
    "coverUrl": "https://your-domain.com/path/to/cover.png",
    "id": 123
}
```

### 4. 封面生成测试接口

**接口**: `POST /api/storybook-cover/generate`

**参数**:
- `pdfUrl`: PDF文件URL（查询参数）

**返回示例**:
```json
{
    "success": true,
    "message": "封面生成成功",
    "coverUrl": "https://your-domain.com/path/to/cover.png"
}
```

### 5. PDF文件验证接口

**接口**: `GET /api/storybook-cover/validate-pdf`

**参数**:
- `pdfUrl`: PDF文件URL（查询参数）

**返回示例**:
```json
{
    "success": true,
    "isValid": true,
    "message": "PDF文件有效"
}
```

## 核心服务类

### StorybookCoverService

负责PDF封面生成的核心服务，主要方法：

- `generateCoverFromPdf(String pdfUrl)`: 从PDF生成封面
- `isValidPdf(String pdfUrl)`: 验证PDF文件有效性
- `generateCoverImageUrl(String originalUrl)`: 生成封面图片URL

### 技术特性

1. **高质量渲染**: 使用150 DPI渲染封面，保证图片质量
2. **智能缩放**: 自动缩放过大的图片，避免存储空间浪费
3. **错误处理**: 完善的异常处理和日志记录
4. **异步处理**: 封面生成不阻塞主流程
5. **域名替换**: 自动替换OSS URL为自定义域名

## 使用流程

### 自动生成封面

1. 用户上传PDF绘本
2. 系统保存绘本元数据
3. 系统检测到PDF文件且未生成封面
4. 异步生成封面并更新数据库
5. 前端展示时自动包含封面信息

### 手动生成封面

1. 调用手动生成封面接口
2. 系统验证权限和文件类型
3. 生成封面并更新数据库
4. 返回封面URL

## 配置说明

确保以下配置正确：

1. **OSS配置**: 确保阿里云OSS配置正确
2. **PDF处理**: 确保PDFBox依赖已添加
3. **域名配置**: 确保自定义域名配置正确

## 注意事项

1. 只有PDF文件才会生成封面，图片文件无需生成
2. 封面生成是异步的，可能需要一些时间
3. 如果封面生成失败，可以手动重新生成
4. 封面图片会占用OSS存储空间，请注意成本控制

## 错误处理

常见错误及解决方案：

1. **PDF文件无效**: 检查PDF文件是否损坏或格式不正确
2. **封面生成失败**: 检查OSS配置和网络连接
3. **权限不足**: 确保用户有操作该绘本的权限
4. **文件类型错误**: 只有PDF文件才能生成封面

## 性能优化

1. 使用缓冲流读取PDF文件
2. 启用PDF子采样减少内存使用
3. 智能缩放避免存储空间浪费
4. 异步处理不阻塞主流程
