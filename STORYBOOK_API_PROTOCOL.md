# 绘本管理API前后端交互协议

## 概述
绘本管理功能支持图片和PDF文件上传，后端直接返回Storybook实体而非DTO。

## API接口

### 1. 上传绘本
**接口**: `POST /storybook/upload`

**请求体**: StorybookRequest
```json
{
  "name": "绘本名称",
  "originalFilename": "原始文件名",
  "ossUrl": "OSS存储URL",
  "fileSize": 1024000,
  "fileType": "image/jpeg | application/pdf",
  "wxNickname": "微信昵称",
  "wxId": "微信ID",
  "childId": 123,
  "description": "绘本描述",
  "tags": "标签JSON",
  "isImage": true
}
```

**响应**: Storybook实体
```json
{
  "id": 1,
  "name": "绘本名称",
  "originalFilename": "原始文件名",
  "ossUrl": "OSS存储URL",
  "fileSize": 1024000,
  "fileType": "image/jpeg",
  "uploadTime": "2025-01-06T10:30:00",
  "wxNickname": "微信昵称",
  "wxId": "微信ID",
  "childId": 123,
  "status": "0",
  "titleRecognized": false,
  "recognizedTitle": null,
  "description": "绘本描述",
  "tags": "标签JSON",
  "isImage": true,
  "createTime": "2025-01-06T10:30:00",
  "updateTime": "2025-01-06T10:30:00"
}
```

### 2. 获取绘本列表
**接口**: `GET /storybook/list`

**参数**:
- `wxId`: 微信ID (必需)
- `childId`: 孩子ID (可选)
- `page`: 页码，从0开始 (默认: 0)
- `size`: 每页大小 (默认: 10)
- `sortBy`: 排序字段 (默认: uploadTime)
- `sortDirection`: 排序方向 (默认: desc)

**响应**: Page<Storybook>
```json
{
  "content": [
    {
      "id": 1,
      "name": "绘本名称",
      "ossUrl": "OSS存储URL",
      "uploadTime": "2025-01-06T10:30:00",
      "fileSize": 1024000,
      "fileType": "image/jpeg",
      "isImage": true,
      // ... 其他字段
    }
  ],
  "totalElements": 100,
  "totalPages": 10,
  "number": 0,
  "size": 10,
  "last": false
}
```

### 3. 获取绘本详情
**接口**: `GET /storybook/{id}`

**响应**: Storybook实体 (同上传响应)

### 4. 删除绘本
**接口**: `DELETE /storybook/{id}?wxId={wxId}`

**响应**:
```json
{
  "success": true,
  "message": "绘本删除成功",
  "id": 1
}
```

### 5. 获取绘本数量
**接口**: `GET /storybook/count?wxId={wxId}&childId={childId}`

**响应**:
```json
{
  "count": 5,
  "wxId": "微信ID",
  "childId": 123
}
```

## 数据库字段映射

### Storybook实体字段
| Java字段名 | 数据库字段名 | 类型 | 说明 |
|-----------|-------------|------|------|
| id | id | BIGINT | 主键 |
| name | name | VARCHAR(255) | 绘本名称 |
| originalFilename | original_filename | VARCHAR(255) | 原始文件名 |
| ossUrl | oss_url | VARCHAR(500) | OSS存储URL |
| fileSize | file_size | BIGINT | 文件大小(字节) |
| fileType | file_type | VARCHAR(50) | 文件类型 |
| uploadTime | upload_date | DATETIME | 上传时间 |
| wxNickname | wx_nickname | VARCHAR(100) | 微信昵称 |
| wxId | wx_id | VARCHAR(100) | 微信ID |
| childId | child_id | BIGINT | 孩子ID |
| status | status | INT | 状态(0:正常,1:删除) |
| titleRecognized | title_recognized | BOOLEAN | 是否识别标题 |
| recognizedTitle | recognized_title | VARCHAR(255) | 识别的标题 |
| description | description | VARCHAR(1000) | 描述 |
| tags | tags | VARCHAR(500) | 标签JSON |
| isImage | is_image | BOOLEAN | 是否图片文件 |
| createTime | created_at | DATETIME | 创建时间 |
| updateTime | updated_at | DATETIME | 更新时间 |

## 前端处理逻辑

### 1. 文件上传流程
1. 显示文件类型选择器 (图片/PDF)
2. 调用对应的文件选择方法
3. 上传到OSS获取URL
4. 构造StorybookRequest发送到后端
5. 后端返回完整的Storybook实体

### 2. 列表显示格式化
```javascript
const formattedStorybooks = newStorybooks.map(item => ({
  id: item.id,
  name: item.name,
  coverUrl: item.ossUrl,
  uploadDate: this.formatUploadDate(item.uploadTime), // 注意：字段名变化
  fileSize: this.formatFileSize(item.fileSize),
  url: item.ossUrl,
  originalData: item // 保存完整原始数据
}));
```

### 3. 文件类型显示
- 图片文件：显示缩略图
- PDF文件：显示蓝紫色背景 + PDF图标
- 根据 `item.originalData.isImage` 判断文件类型

## 重要变化
1. **移除StorybookResponse DTO**：后端直接返回Storybook实体
2. **字段名变化**：
   - `formattedUploadDate` → `uploadTime` (需前端格式化)
   - `formattedFileSize` → `fileSize` (需前端格式化)
   - `uploadDate` → `uploadTime`
3. **新增字段**：
   - `isImage`: 标识文件类型
   - `createTime` / `updateTime`: 继承自BaseEntity
4. **排序字段调整**：前端请求时使用 `sortBy=uploadTime`

## 兼容性说明
- 现有图片绘本自动标记为 `isImage = true`
- 前端根据 `isImage` 字段动态显示不同UI
- 时间格式化在前端统一处理
- 文件大小格式化在前端统一处理 