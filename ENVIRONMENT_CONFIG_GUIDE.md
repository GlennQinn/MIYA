# PalServer 环境配置指南

## 概述

本项目支持多环境配置，Docker 环境主要用于本地开发，其他环境使用远程数据库服务。

## 环境类型

### 1. 本地开发环境 (local)
- **用途**：本地开发和调试
- **数据库**：Docker 容器（MySQL + PostgreSQL + Redis）
- **配置**：`SPRING_PROFILES_ACTIVE=local`

### 2. 开发环境 (dev)
- **用途**：开发团队共享环境
- **数据库**：远程数据库服务
- **配置**：`SPRING_PROFILES_ACTIVE=dev`

### 3. 测试环境 (test)
- **用途**：功能测试和集成测试
- **数据库**：远程测试数据库
- **配置**：`SPRING_PROFILES_ACTIVE=test`

### 4. 生产环境 (prod)
- **用途**：正式线上服务
- **数据库**：生产数据库集群
- **配置**：`SPRING_PROFILES_ACTIVE=prod`

## 配置方法

### 方法1：环境变量
```bash
# 本地开发
export SPRING_PROFILES_ACTIVE=local

# 开发环境
export SPRING_PROFILES_ACTIVE=dev

# 测试环境
export SPRING_PROFILES_ACTIVE=test

# 生产环境
export SPRING_PROFILES_ACTIVE=prod
```

### 方法2：JVM参数
```bash
# 启动应用时指定
java -jar -Dspring.profiles.active=local palserver.jar
```

### 方法3：IDE配置
在IDE中设置 `spring.profiles.active=local`

## Docker 环境配置

### 启动本地 Docker 环境
```bash
# 启动Docker服务
./docker/manage.sh start

# 查看服务状态
./docker/manage.sh status

# 设置应用环境为local（使用Docker数据库）
export SPRING_PROFILES_ACTIVE=local
```

### 停止 Docker 环境
```bash
./docker/manage.sh stop
```

## 数据库配置详情

### Local 环境（Docker）
```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/pal_server
    username: pal
    password: pal_pass
  dify:
    datasource:
      url: jdbc:postgresql://127.0.0.1:5432/dify
      username: postgres
      password: difyai123456
  data.redis:
    host: 127.0.0.1
    port: 6379
```

### Dev 环境（远程）
```yaml
spring:
  datasource:
    url: jdbc:mysql://rm-0jl64v0752831qvs7.mysql.rds.aliyuncs.com:3306/pal-server
    username: root
    password: admin_pass
  dify:
    datasource:
      url: jdbc:postgresql://172.17.0.2:5432/dify
      username: postgres
      password: difyai123456
```

## 使用建议

### 环境选择建议
- **本地开发**：使用 `local` profile + Docker 服务
- **团队开发**：使用 `dev` profile + 远程数据库  
- **测试环境**：使用 `test` profile + 测试数据库
- **生产环境**：使用 `prod` profile + 生产数据库

## 常见问题

### Q1: 如何确认当前环境？
```bash
echo $SPRING_PROFILES_ACTIVE
```

### Q2: Docker 启动失败怎么办？
1. 检查环境变量：`echo $SPRING_PROFILES_ACTIVE`
2. 检查 Docker 服务：`docker info`
3. 查看详细日志：`./docker/manage.sh logs`

### Q3: 生产环境误启动 Docker 怎么办？
```bash
# 立即停止所有 Docker 服务
./docker/manage.sh stop clean

# 或者直接停止
docker-compose down -v
```

### Q4: 如何同时使用本地 Docker 和远程环境？
```bash
# 启动本地 Docker（数据库服务）
./docker/manage.sh start

# 使用远程环境配置启动应用
export SPRING_PROFILES_ACTIVE=dev
mvn spring-boot:run
```

## 最佳实践

### 本地开发
1. 始终使用 `local` profile
2. 使用 Docker 容器作为数据库
3. 定期清理 Docker 资源

### 开发环境
1. 使用远程开发数据库
2. 不要启动本地 Docker
3. 确保环境变量正确设置

### 生产环境
1. 严格禁止使用 Docker 容器
2. 使用生产数据库集群
3. 定期检查环境配置

## 最佳实践建议

### 配置管理
1. 生产环境密码使用环境变量或密钥管理服务
2. 定期轮换数据库密码
3. 监控数据库连接情况
4. 合理选择环境配置

## 联系支持

如有配置问题，请联系开发团队或查看项目文档。 