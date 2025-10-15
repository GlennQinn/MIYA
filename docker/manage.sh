#!/bin/bash

# Docker环境管理脚本
# 提供统一的Docker环境操作入口

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"

echo "=== PalServer Docker环境管理工具 ==="

# 显示服务状态
show_status() {
    echo "Docker服务状态："
    echo "================"
    
    # 检查Docker是否运行
    if ! docker info >/dev/null 2>&1; then
        echo "❌ Docker服务未运行"
        echo "请启动Docker服务后再试"
        return 1
    fi
    
    echo "✅ Docker服务正常"
    echo ""
    
    # 显示容器状态
    echo "容器状态："
    echo "----------"
    
    containers=("pal-redis" "pal-mysql" "pal-postgres" "pal-adminer")
    
    for container in "${containers[@]}"; do
        if docker ps --filter "name=$container" --filter "status=running" | grep -q "$container"; then
            echo "✅ $container: 运行中"
        elif docker ps -a --filter "name=$container" | grep -q "$container"; then
            echo "⏸️  $container: 已停止"
        else
            echo "❌ $container: 不存在"
        fi
    done
    
    echo ""
    
    # 显示端口占用
    echo "端口状态："
    echo "----------"
    ports=("3306:MySQL" "5432:PostgreSQL" "6379:Redis" "8002:RedisInsight" "8081:Adminer")
    
    for port_info in "${ports[@]}"; do
        port=$(echo "$port_info" | cut -d':' -f1)
        service=$(echo "$port_info" | cut -d':' -f2)
        
        if lsof -i ":$port" >/dev/null 2>&1; then
            echo "✅ $port ($service): 已占用"
        else
            echo "⭕ $port ($service): 空闲"
        fi
    done
    
    echo ""
    
    # 显示数据卷状态
    echo "数据卷状态："
    echo "----------"
    volumes=("pal_redis_data" "pal_mysql_data" "pal_postgres_data")
    
    for volume in "${volumes[@]}"; do
        if docker volume ls | grep -q "$volume"; then
            size=$(docker system df -v | grep "$volume" | awk '{print $3}' || echo "unknown")
            echo "✅ $volume: 存在 ($size)"
        else
            echo "❌ $volume: 不存在"
        fi
    done
}

# 启动服务
start_services() {
    echo "启动Docker服务..."
    
    cd "$PROJECT_ROOT"
    
    if [ "$1" = "clean" ]; then
        echo "清理并重新创建所有服务..."
        docker-compose down -v
        docker-compose up -d --build
    else
        echo "启动现有服务..."
        docker-compose up -d
    fi
    
    echo ""
    echo "等待服务启动..."
    sleep 5
    
    # 检查健康状态
    echo "检查服务健康状态..."
    containers=("pal-redis" "pal-mysql" "pal-postgres")
    
    for container in "${containers[@]}"; do
        echo -n "检查 $container..."
        
        # 等待最多30秒
        for i in {1..30}; do
            if docker exec "$container" echo "ok" >/dev/null 2>&1; then
                echo " ✅"
                break
            fi
            
            if [ $i -eq 30 ]; then
                echo " ❌ 超时"
            else
                echo -n "."
                sleep 1
            fi
        done
    done
    
    echo ""
    echo "服务启动完成！"
    show_access_info
}

# 停止服务
stop_services() {
    echo "停止Docker服务..."
    
    cd "$PROJECT_ROOT"
    
    if [ "$1" = "clean" ]; then
        echo "停止并删除所有容器和网络..."
        docker-compose down
    else
        echo "停止服务（保留容器）..."
        docker-compose stop
    fi
    
    echo "服务已停止"
}

# 重启服务
restart_services() {
    echo "重启Docker服务..."
    stop_services
    sleep 2
    start_services
}

# 显示访问信息
show_access_info() {
    echo "服务访问信息："
    echo "=============="
    
    # 获取本机IP（用于局域网访问）
    local_ip=$(ifconfig | grep "inet " | grep -v 127.0.0.1 | head -1 | awk '{print $2}' | sed 's/addr://')
    
    echo "MySQL数据库:"
    echo "  本地访问: localhost:3306"
    echo "  局域网访问: $local_ip:3306"
    echo "  用户名: root / pal"
    echo "  密码: root123 / pal_pass"
    echo "  数据库: pal_server"
    echo ""
    
    echo "PostgreSQL数据库:"
    echo "  本地访问: localhost:5432"
    echo "  局域网访问: $local_ip:5432"
    echo "  用户名: postgres"
    echo "  密码: difyai123456"
    echo "  数据库: dify"
    echo ""
    
    echo "Redis:"
    echo "  本地访问: localhost:6379"
    echo "  局域网访问: $local_ip:6379"
    echo "  RedisInsight: http://localhost:8002"
    echo ""
    
    echo "数据库管理工具:"
    echo "  Adminer: http://localhost:8081"
    echo "  局域网访问: http://$local_ip:8081"
    echo ""
}

# 查看日志
show_logs() {
    cd "$PROJECT_ROOT"
    
    if [ -n "$1" ]; then
        echo "查看 $1 服务日志..."
        docker-compose logs -f "$1"
    else
        echo "查看所有服务日志..."
        docker-compose logs -f
    fi
}

# 进入容器
enter_container() {
    local service="$1"
    
    case "$service" in
        mysql)
            echo "进入MySQL容器..."
            docker exec -it pal-mysql mysql -u root -proot123
            ;;
        postgres)
            echo "进入PostgreSQL容器..."
            docker exec -it pal-postgres psql -U dify -d dify
            ;;
        redis)
            echo "进入Redis容器..."
            docker exec -it pal-redis redis-cli
            ;;
        *)
            if [ -n "$service" ]; then
                echo "进入 $service 容器shell..."
                docker exec -it "pal-$service" sh
            else
                echo "请指定要进入的服务: mysql, postgres, redis"
            fi
            ;;
    esac
}

# 数据操作
data_operations() {
    case "$1" in
        export)
            echo "数据导出操作..."
            cd "$SCRIPT_DIR"
            ./scripts/export-data.sh "${@:2}"
            ;;
        import)
            echo "数据导入操作..."
            cd "$SCRIPT_DIR"
            ./scripts/import-data.sh "${@:2}"
            ;;
        list)
            echo "列出数据文件..."
            cd "$SCRIPT_DIR"
            ./scripts/import-data.sh --list
            ;;
        *)
            echo "数据操作选项:"
            echo "  export [--mysql|--postgres|--all] DB_NAME  # 导出数据"
            echo "  import [--file FILE] [--database DB_NAME]  # 导入数据"
            echo "  list                                       # 列出可用数据文件"
            ;;
    esac
}

# 数据库模式更新
update_schema() {
    case "$1" in
        storybook)
            echo "更新 storybook 表结构..."
            cd "$SCRIPT_DIR"
            ./scripts/update-storybook-schema.sh
            ;;
        *)
            echo "数据库模式更新选项:"
            echo "  storybook       # 更新 storybook 表字段名（created_at->create_time, updated_at->update_time）"
            ;;
    esac
}

# 清理操作
cleanup() {
    echo "Docker环境清理..."
    
    echo "1. 停止并删除所有容器..."
    cd "$PROJECT_ROOT"
    docker-compose down -v
    
    echo "2. 删除未使用的镜像..."
    docker image prune -f
    
    echo "3. 删除未使用的网络..."
    docker network prune -f
    
    echo "4. 显示剩余资源..."
    echo "数据卷 (不会自动删除):"
    docker volume ls | grep "pal_"
    
    echo ""
    echo "清理完成！"
    echo "注意：数据卷已保留，如需完全清理请手动删除"
}

# 显示使用说明
show_usage() {
    echo "用法: $0 [命令] [选项]"
    echo ""
    echo "命令:"
    echo "  start [clean]       启动所有服务（clean: 重新创建）"
    echo "  stop [clean]        停止所有服务（clean: 删除容器）"
    echo "  restart             重启所有服务"
    echo "  status              显示服务状态"
    echo "  logs [服务名]       查看日志"
    echo "  enter [服务名]      进入容器（mysql|postgres|redis）"
    echo "  data [操作]         数据操作（export|import|list）"
    echo "  schema [表名]       数据库模式更新"
    echo "  info                显示访问信息"
    echo "  cleanup             清理Docker环境"
    echo "  help                显示此帮助信息"
    echo ""
    echo "示例:"
    echo "  $0 start                    # 启动所有服务"
    echo "  $0 start clean              # 清理并重新创建所有服务"
    echo "  $0 logs mysql               # 查看MySQL日志"
    echo "  $0 enter mysql              # 进入MySQL客户端"
    echo "  $0 data export --all        # 导出所有数据库"
    echo "  $0 data import --list       # 列出可导入的数据文件"
    echo "  $0 schema storybook         # 更新storybook表结构"
}

# 主命令处理
case "${1:-help}" in
    start)
        start_services "$2"
        ;;
    stop)
        stop_services "$2"
        ;;
    restart)
        restart_services
        ;;
    status)
        show_status
        ;;
    logs)
        show_logs "$2"
        ;;
    enter)
        enter_container "$2"
        ;;
    data)
        data_operations "${@:2}"
        ;;
    schema)
        update_schema "$2"
        ;;
    info)
        show_access_info
        ;;
    cleanup)
        cleanup
        ;;
    help|--help|-h)
        show_usage
        ;;
    *)
        echo "错误：未知命令 $1"
        echo ""
        show_usage
        exit 1
        ;;
esac 