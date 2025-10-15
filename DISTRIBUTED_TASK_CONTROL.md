# 分布式任务控制实现说明

## 概述

本项目使用Redisson实现分布式任务控制，确保在多节点部署环境下，同一孩子的英语评估任务不会重复执行。

## 实现原理

### 1. 分布式锁机制
- 使用Redisson的`RLock`实现分布式锁
- 锁的键格式：`assessment:lock:child:{childId}`
- 锁的过期时间：10分钟（防止异常情况下锁无法释放）

### 2. 任务检测流程
```java
// 检查任务是否在运行
public boolean isAssessmentTaskRunning(String childId) {
    if (redissonClient == null) {
        return false; // 单机模式
    }
    
    String lockKey = ASSESSMENT_LOCK_PREFIX + childId;
    RLock lock = redissonClient.getLock(lockKey);
    return lock.isLocked(); // 检查锁是否被持有
}
```

### 3. 异步任务执行
```java
@Async
public void triggerEnglishAssessmentAsync(String childId) {
    // 1. 尝试获取分布式锁
    boolean acquired = lock.tryLock(0, LOCK_EXPIRE_TIME, LOCK_TIME_UNIT);
    
    if (!acquired) {
        // 2. 如果获取失败，说明其他节点正在执行，跳过
        log.warn("任务已在其他节点运行中，跳过执行");
        return;
    }
    
    try {
        // 3. 执行评估任务
        DailyTask.updateChildEnglishLevelById.accept(childId);
    } finally {
        // 4. 释放锁
        lock.unlock();
    }
}
```

## 配置要求

### 1. Redis配置
在`application.yaml`中配置Redis连接：
```yaml
spring:
  redis:
    redisson:
      enabled: true
      mode: single
      address: redis://localhost:6379
      password: your_password
      database: 0
```

### 2. 支持的模式
- **single**: 单机模式
- **cluster**: 集群模式
- **sentinel**: 哨兵模式
- **master-slave**: 主从模式

## 容错机制

### 1. 单机模式支持
- 如果未配置Redisson，自动降级为单机模式
- 单机模式下直接执行任务，不进行分布式控制

### 2. 锁超时保护
- 设置锁的过期时间为10分钟
- 即使任务异常终止，锁也会自动释放
- 防止死锁情况

### 3. 异常处理
- 获取锁失败时的处理
- 任务执行异常时的处理
- 锁释放异常时的处理

## 日志记录

### 1. 调试日志
```
检查评估任务状态，childId: {}, 任务运行中: {}
Redisson未配置，单机模式下认为没有评估任务运行
```

### 2. 信息日志
```
成功获取分布式锁，开始异步执行英语评估任务
英语评估任务完成，childId: {}
英语评估任务分布式锁已释放
```

### 3. 警告日志
```
英语评估任务已在其他节点运行中，跳过执行，childId: {}
```

### 4. 错误日志
```
英语评估任务执行失败，childId: {}, error: {}
获取分布式锁被中断，childId: {}, error: {}
分布式锁操作异常，childId: {}, error: {}
释放分布式锁失败，childId: {}, error: {}
```

## 性能特点

### 1. 高效检测
- 使用`tryLock(0, ...)`立即返回，不等待
- 避免阻塞线程，提高系统响应性

### 2. 资源保护
- 确保同一孩子的评估任务不会并发执行
- 避免重复的大模型调用，节省计算资源

### 3. 可扩展性
- 支持水平扩展，多节点部署
- 自动协调各节点间的任务执行

## 使用示例

### 1. 控制器调用
```java
@GetMapping("/{id}/trigger_level")
public ResponseEntity<String> triggerChildEnglishLevel(@PathVariable String id) {
    // 检查是否已有任务在运行
    if (childInfoService.isAssessmentTaskRunning(id)) {
        return ResponseEntity.ok("该孩子的英语评估任务正在进行中，请耐心等待完成后再试");
    }
    
    // 异步启动评估任务
    childInfoService.triggerEnglishAssessmentAsync(id);
    return ResponseEntity.ok("英语评估已开始，通常需要5分钟时间完成");
}
```

### 2. 前端处理
```javascript
// 前端会收到后端返回的状态消息
// 如果任务已在运行，会提示用户等待
// 如果任务成功启动，会提示用户耐心等待5分钟
```

## 监控建议

### 1. 锁监控
- 监控Redis中的锁键数量
- 监控锁的持有时间
- 设置锁数量异常告警

### 2. 任务监控
- 监控评估任务的执行时间
- 监控任务成功/失败率
- 设置任务超时告警

### 3. 系统监控
- 监控各节点的任务分布
- 监控Redis连接状态
- 监控系统资源使用情况 