# PalServer Docker开发环境指南

## 概述

本项目提供了完整的Docker开发环境，包含Redis、MySQL、PostgreSQL等服务，支持数据持久化和便捷的数据导入导出功能。

## 🚀 快速开始

### 1. 启动环境

```bash
# 启动所有服务
./docker/manage.sh start

# 清理并重新创建所有服务
./docker/manage.sh start clean
```

### 2. 查看状态

```bash
# 查看服务状态
./docker/manage.sh status

# 查看访问信息
./docker/manage.sh info
```

## 📦 服务组件

### Redis
- **端口**: 6379
- **管理界面**: http://localhost:8001 (RedisInsight)
- **数据持久化**: `pal_redis_data` 数据卷

### MySQL
- **端口**: 3306
- **数据库**: `pal-server`
- **用户**: `root` (密码: `root123`) / `pal` (密码: `pal123`)
- **数据持久化**: `pal_mysql_data` 数据卷

### PostgreSQL
- **端口**: 5432
- **数据库**: `dify`
- **用户**: `dify` (密码: `dify123`)
- **数据持久化**: `pal_postgres_data` 数据卷

### Adminer (数据库管理工具)
- **访问地址**: http://localhost:8080
- **支持**: MySQL、PostgreSQL

## 🛠 管理命令

### 基础操作
```bash
# 启动服务
./docker/manage.sh start

# 停止服务
./docker/manage.sh stop

# 重启服务
./docker/manage.sh restart

# 查看状态
./docker/manage.sh status

# 查看日志
./docker/manage.sh logs
./docker/manage.sh logs mysql  # 查看特定服务日志
```

### 数据库操作
```bash
# 进入MySQL客户端
./docker/manage.sh enter mysql

# 进入PostgreSQL客户端
./docker/manage.sh enter postgres

# 进入Redis客户端
./docker/manage.sh enter redis
```

## 📊 数据管理

### 数据文件约定

数据文件应放置在 `src/main/resources/sql/data/` 目录下，文件名格式：
- `{数据库名}_{时间戳}_{数据库类型}_data.sql`
- `{数据库名}_{时间戳}_{数据库类型}_data.sql.zip`

示例：
- `pal-server_2025-06-05_20-18-51_mysql_data.sql.zip`
- `dify_2025-06-01_16-59-37_pgsql_data.sql`

### 数据导出

```bash
# 导出所有数据库
./docker/manage.sh data export --all

# 导出MySQL数据库
./docker/manage.sh data export --mysql pal-server

# 导出PostgreSQL数据库
./docker/manage.sh data export --postgres dify
```

### 数据导入

```bash
# 列出可用的数据文件
./docker/manage.sh data list

# 自动检测并导入数据文件
./docker/manage.sh data import --file pal-server_backup.sql

# 强制指定数据库类型导入
./docker/manage.sh data import --file dify_backup.sql --postgres

# 导入到指定数据库
./docker/manage.sh data import --file backup.zip --database mydb
```

## 🔄 数据持久化

### 数据卷说明

所有数据都存储在Docker命名数据卷中，重启容器不会丢失数据：

- `pal_redis_data`: Redis数据
- `pal_mysql_data`: MySQL数据
- `pal_postgres_data`: PostgreSQL数据

### 数据备份策略

1. **自动初始化**: 容器首次启动时会自动导入 `data` 目录中的数据文件
2. **手动导入**: 使用导入脚本可随时导入新数据
3. **定期导出**: 使用导出脚本定期备份生产数据

## 🎯 生产数据同步

### 周期性数据更新流程

1. **从生产环境导出数据**
   ```bash
   # 在生产服务器上执行
   mysqldump -u user -p database_name > pal-server_$(date +%Y-%m-%d_%H-%M-%S)_mysql_data.sql
   pg_dump -U user database_name > dify_$(date +%Y-%m-%d_%H-%M-%S)_pgsql_data.sql
   ```

2. **将数据文件传输到开发环境**
   ```bash
   # 将文件放置到 src/main/resources/sql/data/ 目录
   scp production:/path/to/backup.sql src/main/resources/sql/data/
   ```

3. **导入到本地环境**
   ```bash
   # 列出文件并选择要导入的文件
   ./docker/manage.sh data list
   
   # 导入指定文件
   ./docker/manage.sh data import --file filename.sql
   ```

## 🐛 故障排除

### 常见问题

1. **端口冲突**
   ```bash
   # 检查端口占用
   lsof -i :3306
   lsof -i :5432
   lsof -i :6379
   
   # 修改 compose.yaml 中的端口映射
   ```

2. **容器启动失败**
   ```bash
   # 查看详细日志
   ./docker/manage.sh logs
   
   # 重新创建容器
   ./docker/manage.sh start clean
   ```

3. **数据导入失败**
   ```bash
   # 检查文件格式和权限
   ls -la src/main/resources/sql/data/
   
   # 手动导入测试
   ./docker/manage.sh enter mysql
   ```

4. **清理环境**
   ```bash
   # 完全清理环境（保留数据卷）
   ./docker/manage.sh cleanup
   
   # 删除所有数据卷（危险操作）
   docker volume rm $(docker volume ls -q | grep pal_)
   ```

## 🔧 自定义配置

### MySQL配置调优

编辑 `docker/mysql/my.cnf` 文件：
```ini
[mysqld]
innodb_buffer_pool_size=512M  # 根据内存调整
max_connections=500           # 根据需求调整
```

### 环境变量配置

编辑 `compose.yaml` 修改默认配置：
```yaml
environment:
  MYSQL_ROOT_PASSWORD: your_password
  MYSQL_DATABASE: your_database
  POSTGRES_PASSWORD: your_password
```

## 📝 开发建议

1. **本地开发**: 使用Docker环境进行本地开发和测试
2. **数据同步**: 定期从生产环境同步数据保持开发环境最新
3. **版本控制**: 不要将敏感的生产数据提交到版本控制系统
4. **性能优化**: 根据开发需求调整容器资源配置

## 🔗 相关链接

- [Docker Compose 文档](https://docs.docker.com/compose/)
- [MySQL 文档](https://dev.mysql.com/doc/)
- [PostgreSQL 文档](https://www.postgresql.org/docs/)
- [Redis 文档](https://redis.io/documentation)

## 📞 技术支持

如遇到问题，请检查：
1. Docker服务是否正常运行
2. 端口是否被占用
3. 数据文件格式是否正确
4. 容器日志中的错误信息 