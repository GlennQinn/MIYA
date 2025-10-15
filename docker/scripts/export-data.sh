#!/bin/bash

# 数据库导出脚本
# 导出MySQL和PostgreSQL数据到 src/main/resources/sql/data 目录

set -e

# 配置
TIMESTAMP=$(date +"%Y-%m-%d_%H-%M-%S")
DATA_DIR="../src/main/resources/sql/data"
BACKUP_DIR="$DATA_DIR"

# 确保目录存在
mkdir -p "$BACKUP_DIR"

echo "=== 开始数据库导出 ==="
echo "时间戳: $TIMESTAMP"

# 导出MySQL数据库
export_mysql() {
    local db_name="$1"
    local container_name="pal-mysql"
    
    echo "导出MySQL数据库: $db_name"
    
    # 检查容器是否运行
    if ! docker ps --filter "name=$container_name" --filter "status=running" | grep -q "$container_name"; then
        echo "错误：MySQL容器 $container_name 未运行"
        return 1
    fi
    
    local output_file="$BACKUP_DIR/${db_name}_${TIMESTAMP}_mysql_data.sql"
    
    # 执行导出
    docker exec "$container_name" mysqldump \
        -u root -proot123 \
        --single-transaction \
        --routines \
        --triggers \
        --events \
        --hex-blob \
        --default-character-set=utf8mb4 \
        "$db_name" > "$output_file"
    
    if [ $? -eq 0 ]; then
        echo "MySQL数据库 $db_name 导出成功: $output_file"
        
        # 压缩文件（如果超过10MB）
        file_size=$(stat -f%z "$output_file" 2>/dev/null || stat -c%s "$output_file" 2>/dev/null || echo 0)
        if [ "$file_size" -gt 10485760 ]; then
            echo "文件较大，正在压缩..."
            zip -j "$output_file.zip" "$output_file" && rm "$output_file"
            echo "已压缩为: $output_file.zip"
        fi
    else
        echo "MySQL数据库 $db_name 导出失败"
        rm -f "$output_file"
        return 1
    fi
}

# 导出PostgreSQL数据库
export_postgres() {
    local db_name="$1"
    local container_name="pal-postgres"
    
    echo "导出PostgreSQL数据库: $db_name"
    
    # 检查容器是否运行
    if ! docker ps --filter "name=$container_name" --filter "status=running" | grep -q "$container_name"; then
        echo "错误：PostgreSQL容器 $container_name 未运行"
        return 1
    fi
    
    local output_file="$BACKUP_DIR/${db_name}_${TIMESTAMP}_pgsql_data.sql"
    
    # 执行导出
    docker exec "$container_name" pg_dump \
        -U dify \
        -h localhost \
        --verbose \
        --clean \
        --if-exists \
        --create \
        --encoding=UTF8 \
        "$db_name" > "$output_file"
    
    if [ $? -eq 0 ]; then
        echo "PostgreSQL数据库 $db_name 导出成功: $output_file"
        
        # 压缩文件（如果超过10MB）
        file_size=$(stat -f%z "$output_file" 2>/dev/null || stat -c%s "$output_file" 2>/dev/null || echo 0)
        if [ "$file_size" -gt 10485760 ]; then
            echo "文件较大，正在压缩..."
            zip -j "$output_file.zip" "$output_file" && rm "$output_file"
            echo "已压缩为: $output_file.zip"
        fi
    else
        echo "PostgreSQL数据库 $db_name 导出失败"
        rm -f "$output_file"
        return 1
    fi
}

# 显示使用说明
show_usage() {
    echo "用法: $0 [选项]"
    echo ""
    echo "选项:"
    echo "  -m, --mysql DB_NAME     导出MySQL数据库"
    echo "  -p, --postgres DB_NAME  导出PostgreSQL数据库"
    echo "  -a, --all              导出所有数据库"
    echo "  -h, --help             显示此帮助信息"
    echo ""
    echo "示例:"
    echo "  $0 --mysql pal-server           # 导出MySQL的pal-server数据库"
    echo "  $0 --postgres dify               # 导出PostgreSQL的dify数据库"
    echo "  $0 --all                         # 导出所有数据库"
}

# 导出所有数据库
export_all() {
    echo "导出所有数据库..."
    
    # 导出默认的MySQL数据库
    export_mysql "pal-server"
    
    # 导出默认的PostgreSQL数据库
    export_postgres "dify"
    
    echo "所有数据库导出完成"
}

# 参数解析
case "$1" in
    -m|--mysql)
        if [ -z "$2" ]; then
            echo "错误：请指定MySQL数据库名"
            show_usage
            exit 1
        fi
        export_mysql "$2"
        ;;
    -p|--postgres)
        if [ -z "$2" ]; then
            echo "错误：请指定PostgreSQL数据库名"
            show_usage
            exit 1
        fi
        export_postgres "$2"
        ;;
    -a|--all)
        export_all
        ;;
    -h|--help|"")
        show_usage
        ;;
    *)
        echo "错误：未知选项 $1"
        show_usage
        exit 1
        ;;
esac

echo "=== 数据库导出完成 ===" 