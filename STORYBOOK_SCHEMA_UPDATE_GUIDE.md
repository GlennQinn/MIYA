# Storybook 表结构更新指南

## 概述

本指南说明如何将 `storybook` 表的字段名称从 `created_at`/`updated_at` 修改为 `create_time`/`update_time`，以与 `BaseEntity` 保持一致。

## 问题背景

- **BaseEntity 字段**：Java 中使用 `createTime`, `updateTime`（驼峰命名）
- **数据库映射**：通过 `CustomCamelCasePhysicalNamingStrategy` 自动转换为 `create_time`, `update_time`（下划线命名）
- **storybook 表**：之前使用了 `created_at`, `updated_at`，与 BaseEntity 不一致

## 修改内容

### 1. 数据库脚本修改

#### 原始创建脚本
- 文件：`src/main/resources/sql/20250622_create_storybook_table.sql`
- 修改：将 `created_at`/`updated_at` 改为 `create_time`/`update_time`

#### 新增迁移脚本
- 文件：`src/main/resources/sql/20250626_alter_storybook_table.sql`
- 用途：修改现有表结构

### 2. Java 代码修改

#### Storybook 实体类
- **字段名统一**：`uploadDate` → `uploadTime`
- **数据类型统一**：所有时间字段使用 `java.util.Date`

#### Repository 类
- **方法名更新**：所有包含 `UploadDate` 的方法名改为 `UploadTime`
- **参数类型**：从 `LocalDateTime` 改为 `Date`

#### Service 类
- **日期格式化**：从 `DateTimeFormatter` 改为 `SimpleDateFormat`
- **字段访问**：更新所有 `uploadDate` 相关的方法调用

#### DTO 类
- **字段统一**：`uploadDate` → `uploadTime`

## 使用 Docker 环境更新

### 方法一：使用管理脚本（推荐）

```bash
# 启动 Docker 服务
./docker/manage.sh start

# 更新 storybook 表结构
./docker/manage.sh schema storybook
```

### 方法二：手动执行脚本

```bash
# 直接运行更新脚本
./docker/scripts/update-storybook-schema.sh
```

### 方法三：手动执行 SQL

```bash
# 进入 MySQL 容器
./docker/manage.sh enter mysql

# 执行以下 SQL 命令
ALTER TABLE storybook 
CHANGE COLUMN created_at create_time datetime(6) DEFAULT CURRENT_TIMESTAMP(6) COMMENT '创建时间';

ALTER TABLE storybook 
CHANGE COLUMN updated_at update_time datetime(6) DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT '更新时间';
```

## 生产环境更新

### 1. 备份数据

```sql
-- 创建表备份
CREATE TABLE storybook_backup AS SELECT * FROM storybook;
```

### 2. 执行迁移脚本

```sql
-- 执行迁移
source /path/to/20250626_alter_storybook_table.sql;
```

### 3. 验证更新

```sql
-- 检查表结构
DESCRIBE storybook;

-- 验证数据完整性
SELECT COUNT(*) FROM storybook;
SELECT COUNT(*) FROM storybook_backup;
```

## 验证步骤

### 1. 检查表结构

```sql
SHOW COLUMNS FROM storybook;
```

应该看到：
- `create_time` datetime(6) DEFAULT CURRENT_TIMESTAMP(6)
- `update_time` datetime(6) DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)

### 2. 测试应用程序

1. 启动应用程序
2. 创建新的 storybook 记录
3. 更新现有记录
4. 验证时间字段是否正确填充

### 3. 检查日志

查看应用程序日志，确保没有与字段映射相关的错误。

## 注意事项

1. **字段映射**：确保 JPA 实体与数据库表字段名称一致
2. **数据类型**：统一使用 `java.util.Date` 而非 `LocalDateTime`
3. **精度设置**：数据库字段使用 `datetime(6)` 支持微秒精度
4. **索引维护**：现有索引不受影响，因为只是重命名字段
5. **应用兼容**：确保所有相关的查询和映射都已更新

## 回滚方案

如果需要回滚，可以执行相反的操作：

```sql
ALTER TABLE storybook 
CHANGE COLUMN create_time created_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';

ALTER TABLE storybook 
CHANGE COLUMN update_time updated_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';
```

## 总结

通过这次更新，确保了：
- ✅ 字段命名与 BaseEntity 一致
- ✅ 数据类型统一为 Date
- ✅ 自动时间戳功能正常
- ✅ JPA 映射正确
- ✅ 向后兼容性 