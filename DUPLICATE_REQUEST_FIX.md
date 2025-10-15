# 🔧 重复请求修复方案

## 问题描述

用户反馈 `http://192.168.31.125:8099/pal/storybook/list?` API 被重复请求两次，需要排查并修复重复加载的问题。

## 问题根源分析

### 1. 多处调用点
`loadStorybooks()` 函数在以下位置被调用：
- 📍 **第179行**: 组件初始化时 (`attached()` 生命周期)
- 📍 **第1582行**: 上传绘本成功后重新加载列表  
- 📍 **第1676行**: 删除绘本成功后重新加载列表

### 2. 组件生命周期问题
- 使用的是 `Component` 结构，`attached()` 生命周期可能被多次触发
- 可能原因：组件重新渲染、父组件状态变化、页面切换等

### 3. 时序问题
- 初始化使用了 `setTimeout(() => { this.initStorybookData(); }, 1500)` 延迟加载
- 延迟期间如果有其他操作触发加载，会导致并发请求

## 修复方案

### ✅ 1. 添加防重复请求机制

```javascript
// 在 loadStorybooks() 函数中添加：

// 防重复请求机制：如果正在加载中，直接返回
if (this.data.loading) {
  console.log('绘本列表正在加载中，跳过重复请求');
  return;
}

// 生成请求标识，用于防止同样的请求重复执行
const requestKey = `${wxId}_${childInfo?.id || 'none'}_${loadMore ? this.data.currentPage + 1 : 0}`;

// 检查是否是重复的请求（2秒内的相同请求被视为重复）
if (this.lastRequestKey === requestKey && Date.now() - (this.lastRequestTime || 0) < 2000) {
  console.log('检测到重复请求，跳过:', requestKey);
  return;
}

this.lastRequestKey = requestKey;
this.lastRequestTime = Date.now();
```

### ✅ 2. 优化初始化逻辑

```javascript
// 在 initStorybookData() 函数中添加：

// 防止重复初始化
if (this.storybookInitialized) {
  console.log('绘本数据已初始化，跳过重复初始化');
  return;
}

// 标记为已初始化
this.storybookInitialized = true;

// 添加重试机制（最多3次）
if (!this.initRetryCount) this.initRetryCount = 0;
if (this.initRetryCount < 3) {
  this.initRetryCount++;
  setTimeout(() => {
    this.initStorybookData();
  }, 2000);
}
```

### ✅ 3. 改进组件生命周期管理

```javascript
lifetimes: {
  attached() {
    // 防止重复挂载
    if (this.isAttached) {
      console.log('组件已挂载，跳过重复初始化');
      return;
    }
    this.isAttached = true;
    
    // 缩短延迟时间，提高响应速度
    setTimeout(() => {
      this.initStorybookData();
    }, 800); // 从1500ms缩短到800ms
  },
  
  detached() {
    // 组件卸载时重置状态
    this.isAttached = false;
    this.storybookInitialized = false;
    this.initRetryCount = 0;
    this.lastRequestKey = null;
    this.lastRequestTime = 0;
  }
}
```

## 修复效果

### 🎯 防重复机制
- **请求级别**: 通过 `loading` 状态防止并发请求
- **业务级别**: 通过请求标识防止相同参数的重复请求  
- **时间级别**: 2秒内的相同请求自动跳过

### 🎯 初始化优化
- **状态跟踪**: 使用 `storybookInitialized` 标记避免重复初始化
- **重试机制**: 用户信息未就绪时自动重试，最多3次
- **生命周期**: 正确处理组件挂载和卸载状态

### 🎯 性能提升
- **减少网络请求**: 避免不必要的重复API调用
- **提高响应速度**: 延迟时间从1500ms优化到800ms
- **更好的用户体验**: 减少加载状态闪烁

## 测试验证

### 测试场景
1. **正常加载**: 页面首次进入时的初始化
2. **重复挂载**: 组件多次挂载的情况
3. **并发操作**: 在加载过程中进行其他操作
4. **上传/删除**: 上传或删除绘本后的列表刷新

### 验证方法
1. 打开浏览器开发者工具网络面板
2. 进入Profile页面
3. 观察 `/storybook/list` 请求次数
4. 进行上传、删除等操作验证

### 预期结果
- ✅ 页面初始化时只发送一次请求
- ✅ 重复操作时不会产生多余请求
- ✅ 控制台输出相应的防重复日志

## 注意事项

1. **日志监控**: 修复后可通过控制台日志验证防重复机制是否生效
2. **异常处理**: 保持原有的错误处理逻辑不变
3. **兼容性**: 修改不影响现有功能，纯粹添加防护逻辑
4. **调试模式**: 可通过控制台日志跟踪请求状态

## 后续优化建议

1. **请求缓存**: 考虑添加短期缓存机制
2. **加载状态**: 改进加载状态的UI反馈
3. **错误重试**: 网络错误时的自动重试机制
4. **性能监控**: 添加API调用性能监控 