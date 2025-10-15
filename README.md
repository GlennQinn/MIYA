# PalServer

一个基于 Spring Boot 的智能对话服务后端系统。

## 快速开始

### 本地开发环境

1. **启动 Docker 服务**（可选，用于本地数据库）
   ```bash
   ./docker/manage.sh start
   ```

2. **启动应用**
   ```bash
   # 本地环境（使用 Docker 数据库）
   export SPRING_PROFILES_ACTIVE=local
   mvn spring-boot:run
   
   # 或者使用其他环境（使用远程数据库）
   export SPRING_PROFILES_ACTIVE=dev  # 或 test, prod
   mvn spring-boot:run
   ```

### 环境说明

| 环境 | Profile | 数据库类型 |
|------|---------|------------|
| 本地开发 | `local` | Docker 容器 |
| 开发环境 | `dev` | 远程数据库 |
| 测试环境 | `test` | 远程数据库 |
| 生产环境 | `prod` | 远程数据库 |

## 项目结构

```
PalServer/
├── src/main/java/              # Java 源码
├── src/main/resources/         # 配置文件
├── docker/                     # Docker 相关
│   ├── manage.sh              # Docker 管理脚本
│   └── scripts/               # 数据库脚本
├── compose.yaml               # Docker Compose 配置
└── docs/                      # 文档
```

## 主要功能

- 智能对话 API
- 用户管理
- 语音识别与合成
- 文件存储 (OSS)
- 绘本管理
- 多环境配置

## 技术栈

- **框架**: Spring Boot 3.x
- **数据库**: MySQL 8.0, PostgreSQL 15
- **缓存**: Redis
- **容器**: Docker & Docker Compose
- **构建**: Maven

## 配置文件

- `application.yaml` - 主配置文件
- **Local 环境**: 使用 Docker 容器
- **其他环境**: 使用远程数据库服务

## 文档

- [环境配置指南](./ENVIRONMENT_CONFIG_GUIDE.md)
- [Docker 环境指南](./DOCKER_ENVIRONMENT_GUIDE.md)
- [Storybook 表结构更新指南](./STORYBOOK_SCHEMA_UPDATE_GUIDE.md)

## 开发指南

### 本地开发

1. 确保 Docker 已安装并运行
2. 设置环境变量：`export SPRING_PROFILES_ACTIVE=local`
3. 启动依赖服务：`./docker/manage.sh start`
4. 启动应用：`mvn spring-boot:run`
5. 访问 API 文档：http://localhost:8099/pal/swagger-ui.html

### 数据库管理

```bash
# 查看服务状态
./docker/manage.sh status

# 进入 MySQL
./docker/manage.sh enter mysql

# 进入 PostgreSQL
./docker/manage.sh enter postgres

# 查看日志
./docker/manage.sh logs mysql

# 停止服务
./docker/manage.sh stop
```

### 常用端口

- **应用**: 8099
- **MySQL**: 3306
- **PostgreSQL**: 5432
- **Redis**: 6379
- **Adminer**: 8081
- **RedisInsight**: 8002

## 部署

### 生产环境部署

1. 设置环境变量：`SPRING_PROFILES_ACTIVE=prod`
2. 配置远程数据库连接
3. 构建应用：`mvn clean package`
4. 启动应用：`java -jar target/palserver.jar`

## 故障排除

### Docker 启动失败
```bash
# 检查环境
echo $SPRING_PROFILES_ACTIVE

# 检查 Docker
docker info

# 重启服务
./docker/manage.sh restart
```

### 数据库连接失败
1. 确认环境配置正确
2. 检查数据库服务状态
3. 验证连接参数

## 贡献

请遵循以下规范：
1. 使用 `local` profile 进行本地开发
2. 提交前确保测试通过
3. 遵循代码规范和注释要求

## 许可证

[请添加许可证信息]

--- 

# PDF to Image Converter Plugin for Dify

这个 Dify 插件可以将 PDF 文件转换为高质量的图片，支持单页输出和长图合成。支持处理本地文件和远程 URL。

## 功能特点

- 支持本地 PDF 文件和远程 URL
- 自动处理远程文件的下载和清理
- 支持将 PDF 文件转换为单独的图片页面
- 可以生成包含所有页面的长图
- 提供原始尺寸和适中尺寸两种长图版本
- 可自定义 DPI、图片质量等参数
- 自动在页面之间添加间距，提高可读性
- 支持 RGB 颜色模式转换
- 使用 JPEG 格式输出，平衡质量和文件大小

## 系统要求

- Python 3.8 或更高版本
- poppler-utils（pdf2image 的依赖）
- 网络连接（用于处理远程 PDF）

### 安装 poppler-utils

- macOS:
  ```bash
  brew install poppler
  ```

- Ubuntu/Debian:
  ```bash
  sudo apt-get install poppler-utils
  ```

- Windows:
  1. 下载 poppler for Windows
  2. 解压到某个目录
  3. 将该目录添加到系统环境变量 PATH 中

## 使用方法

1. 在 Dify 中安装此插件
2. 在应用编排界面添加 PDF 转图片工具
3. 配置以下参数：
   - `pdf_path`: PDF 文件路径或 URL（必填）
     - 本地文件示例：`/path/to/document.pdf`
     - 远程 URL 示例：`https://example.com/document.pdf`
   - `output_dir`: 输出目录路径（必填）
   - `create_long_image`: 是否创建长图（默认：true）
   - `dpi`: 图片 DPI（默认：200）
   - `quality`: 图片质量（默认：85）

## 输出说明

插件会生成以下文件：
1. 单页图片：`page_1.jpg`, `page_2.jpg`, ...
2. 原始尺寸长图：`combined_long.jpg`
3. 中等尺寸长图：`combined_long_medium.jpg`

## 注意事项

- 确保有足够的磁盘空间，因为图片文件可能会比 PDF 文件大
- 转换大型 PDF 文件可能需要较长时间
- 处理远程文件时需要稳定的网络连接
- 远程文件会被临时下载并在处理后自动清理
- 建议根据实际需求调整 DPI 和质量参数

## 返回结果

插件会返回包含以下信息的字典：
- `success`: 是否成功（布尔值）
- `message`: 处理结果消息
- `individual_images`: 单页图片文件路径列表
- `long_image`: 长图文件路径
- `medium_image`: 中等尺寸长图文件路径
- `source_type`: 源文件类型（'local' 或 'url'）
- `error`: 如果发生错误，包含错误信息 