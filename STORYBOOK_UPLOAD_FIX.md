# 绘本上传功能修复与改进

## 问题总结

### 1. 403状态码问题
**现象**：绘本上传时返回403错误，但头像上传正常工作
**原因分析**：
- 绘本上传在OSS formData中错误添加了`x-oss-security-token`字段
- 后端OSS token API没有返回此字段
- 文件大小限制为5MB，但绘本需要支持更大文件
- 文件目录配置不正确（绘本使用了头像目录）

### 2. 用户体验问题
**现象**：用户需要点击两个不同的按钮来上传图片或PDF
**改进目标**：合并为一个上传按钮，让用户动态选择文件类型

## 解决方案

### 1. 修复OSS上传配置

#### 前端修复（MiniPal/pages/profile/profile.js）
```javascript
// 移除错误的 x-oss-security-token 字段
wx.uploadFile({
  url: ossConfig.host,
  filePath: selectedFile.tempFilePath,
  name: 'file',
  formData: {
    key: fileName,
    policy: ossConfig.policy,
    OSSAccessKeyId: ossConfig.accessId,
    signature: ossConfig.signature,
    // 'x-oss-security-token': ossConfig.securityToken, // 已移除
    success_action_status: '200'
  },
  success: resolve,
  fail: reject
});

// 修改API调用，指定文件类型
config.request({
  url: `/oss/token?type=storybook`, // 指定为绘本类型
  method: 'GET',
  success: resolve,
  fail: reject
})
```

#### 后端改进（PalServer/src/main/java/fun/myia/pal/server/controller/OssController.java）
```java
@GetMapping("/token")
public Map<String, String> getOssToken(
        @Parameter(description = "文件类型：avatar(头像,5MB限制) 或 storybook(绘本,20MB限制)，默认为avatar")
        @RequestParam(value = "type", defaultValue = "avatar") String type) {
    
    // 根据文件类型设置不同的目录和大小限制
    String dir;
    long maxSize;
    
    if ("storybook".equals(type)) {
        dir = "storybook/" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        maxSize = 20 * 1024 * 1024; // 20MB for storybook
    } else {
        dir = "avatar/" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        maxSize = 5 * 1024 * 1024; // 5MB for avatar
    }
    
    // ... 其余逻辑
}
```

### 2. 改进用户界面

#### 统一上传按钮
- 前端保持单一上传按钮 `我要上传`
- 点击后显示文件类型选择器，支持图片和PDF两种格式
- 选择器显示图标，提升用户体验：`📸 选择图片` 和 `📄 选择PDF文件`

#### 文件类型选择器改进
```javascript
showFileTypeSelector() {
  return new Promise((resolve, reject) => {
    wx.showActionSheet({
      itemList: ['📸 选择图片', '📄 选择PDF文件'], // 添加图标
      success: (res) => {
        if (res.tapIndex === 0) {
          this.selectImageFile().then(resolve).catch(reject);
        } else if (res.tapIndex === 1) {
          this.selectPdfFile().then(resolve).catch(reject);
        }
      },
      fail: reject
    });
  });
}
```

## 技术细节

### OSS配置对比
| 类型 | 目录结构 | 大小限制 | 用途 |
|------|----------|----------|------|
| avatar | `avatar/yyyy-MM/` | 5MB | 用户头像 |
| storybook | `storybook/yyyy-MM/` | 20MB | 绘本文件（图片+PDF） |

### 文件类型支持
- **图片格式**：jpg, jpeg, png, gif等（通过`wx.chooseMedia`选择）
- **PDF格式**：pdf文件（通过`wx.chooseMessageFile`选择）
- **文件大小**：最大支持20MB

### 错误处理改进
1. **网络错误**：清晰的错误提示和重试机制
2. **文件大小限制**：前端和后端双重校验
3. **格式验证**：支持的文件类型检查
4. **身份验证**：多重fallback机制确保获取用户身份

## 测试验证

### 测试场景
1. ✅ 上传小于5MB的图片绘本
2. ✅ 上传5-20MB的PDF绘本  
3. ✅ 文件大小超限提示
4. ✅ 不支持格式提示
5. ✅ 网络异常处理
6. ✅ 用户身份验证
7. ✅ 文件类型动态选择

### 预期结果
- 403错误已解决
- 支持图片和PDF两种格式
- 统一的用户界面体验
- 合理的文件大小限制
- 清晰的错误提示

## 相关文件

### 后端文件
- `src/main/java/fun/myia/pal/server/controller/OssController.java`

### 前端文件  
- `MiniPal/pages/profile/profile.js`
- `MiniPal/pages/profile/profile.wxml`

### 文档
- `STORYBOOK_API_PROTOCOL.md` - API协议文档
- `STORYBOOK_UPLOAD_FIX.md` - 本修复文档 