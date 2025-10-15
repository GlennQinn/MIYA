# H5文件上传功能指南

## 功能概述

已成功为H5页面添加完整的文件上传功能，包括：

1. **文件选择界面** - 支持图片和PDF文件选择
2. **文件验证** - 自动验证文件类型和大小（最大20MB）
3. **OSS上传** - 直接上传文件到阿里云OSS
4. **后端保存** - 调用后端API保存绘本元数据
5. **跨环境支持** - 同时支持小程序webview和独立H5环境

## 支持的文件格式

- **图片格式**: JPG, JPEG, PNG, GIF, BMP, WEBP
- **文档格式**: PDF
- **文件大小**: 最大20MB

## 主要功能

### 1. 智能环境检测
- 自动检测是否在微信小程序webview环境中
- 小程序环境：通过postMessage传递文件数据给小程序
- 独立H5环境：直接上传到OSS并保存到后端

### 2. 完整的上传流程
```javascript
// 上传流程
1. 用户选择文件 → 文件验证
2. 获取OSS上传凭证 → 构建上传参数
3. 上传文件到OSS → 获取文件URL
4. 调用后端API → 保存绘本元数据
5. 显示成功信息 → 自动重置或关闭
```

### 3. 错误处理
- 文件格式验证
- 文件大小检查
- 网络请求错误处理  
- 用户友好的错误提示

## 测试方法

### 方法1: 本地HTTP服务器测试
```bash
# 在项目根目录下启动HTTP服务器
python3 -m http.server 8000 --directory src/main/resources/static

# 访问页面
http://localhost:8000/upload.html
```

### 方法2: 通过Spring Boot服务器测试
```bash
# 启动Spring Boot应用
mvn spring-boot:run

# 访问页面
http://localhost:8099/static/upload.html
```

### 方法3: 小程序webview环境测试
- 在小程序中通过webview加载页面
- 测试文件选择和数据传递功能

## 配置说明

### 环境自动判断
H5页面会根据当前域名自动判断环境：

```javascript
// 开发环境检测
if (hostname === 'localhost' || hostname === '127.0.0.1' || hostname.includes('192.168.')) {
    return 'http://192.168.31.125:8099/pal';  // 开发环境
} else {
    return 'https://www.myia.fun/pal';        // 生产环境
}
```

### 手动指定后端地址
也可以通过URL参数指定后端地址：
```
http://localhost:8000/upload.html?baseUrl=http%3A//192.168.31.125%3A8099/pal
```

## 与小程序的集成

### 小程序调用方式
小程序通过webview加载H5页面：
```javascript
// 小程序中的调用
wx.navigateTo({
    url: `/pages/webview-upload/webview-upload?url=${encodeURIComponent(uploadUrl)}`
});
```

### 数据传递
H5页面通过postMessage向小程序传递文件数据：
```javascript
wx.miniProgram.postMessage({
    data: {
        action: 'fileSelected',
        fileInfo: fileInfo,
        fileData: base64Data,
        success: true
    }
});
```

## 主要改进

1. **完整的OSS上传逻辑** - 从小程序迁移了完整的OSS上传流程
2. **后端API集成** - 添加了绘本元数据保存到后端的功能  
3. **环境适配** - 支持开发/生产环境自动切换
4. **错误处理增强** - 更详细的错误信息和用户提示
5. **成功反馈** - 添加上传成功的视觉反馈

## 文件结构

```
src/main/resources/static/
└── upload.html              # 完整的H5文件上传页面
    ├── 文件选择界面
    ├── 文件验证逻辑  
    ├── OSS上传功能
    ├── 后端API调用
    └── 错误处理和用户反馈
```

## 注意事项

1. **网络环境** - 确保能访问OSS和后端API
2. **CORS设置** - 确保后端API支持跨域请求
3. **文件大小** - 注意20MB的文件大小限制
4. **浏览器兼容性** - 使用了现代浏览器API（fetch, FormData等）

## 下一步优化建议

1. 添加上传进度显示
2. 支持多文件批量上传
3. 添加文件预览功能
4. 优化移动端适配
5. 添加拖拽上传支持 