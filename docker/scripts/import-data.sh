#!/bin/bash

# 数据库导入脚本
# 手动导入指定的数据文件到Docker容器中的数据库

set -e

# 配置
DATA_DIR="../src/main/resources/sql/data"
TEMP_DIR="/tmp/db_import"

echo "=== 数据库手动导入工具 ==="

# 导入MySQL数据
import_mysql() {
    local file="$1"
    local db_name="$2"
    local container_name="pal-mysql"
    
    echo "导入到MySQL数据库: $db_name"
    echo "文件: $file"
    
    # 检查容器是否运行
    if ! docker ps --filter "name=$container_name" --filter "status=running" | grep -q "$container_name"; then
        echo "错误：MySQL容器 $container_name 未运行"
        echo "请先启动Docker容器: docker-compose up -d mysql"
        return 1
    fi
    
    # 处理不同格式的文件
    if [[ "$file" == *.zip ]]; then
        echo "解压ZIP文件..."
        mkdir -p "$TEMP_DIR"
        unzip -o "$file" -d "$TEMP_DIR"
        
        # 查找SQL文件
        sql_file=$(find "$TEMP_DIR" -name "*.sql" | head -1)
        if [ -z "$sql_file" ]; then
            echo "错误：ZIP文件中未找到SQL文件"
            rm -rf "$TEMP_DIR"
            return 1
        fi
        
        echo "使用解压出的文件: $(basename $sql_file)"
        file="$sql_file"
    fi
    
    # 确保数据库存在
    echo "确保数据库 $db_name 存在..."
    docker exec "$container_name" mysql -u root -proot123 -e "CREATE DATABASE IF NOT EXISTS \`$db_name\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
    
    # 导入数据
    echo "开始导入数据..."
    docker exec -i "$container_name" mysql -u root -proot123 "$db_name" < "$file"
    
    if [ $? -eq 0 ]; then
        echo "MySQL数据导入成功！"
    else
        echo "MySQL数据导入失败！"
        return 1
    fi
    
    # 清理临时文件
    if [ -d "$TEMP_DIR" ]; then
        rm -rf "$TEMP_DIR"
    fi
}

# 导入PostgreSQL数据
import_postgres() {
    local file="$1"
    local db_name="$2"
    local container_name="pal-postgres"
    
    echo "导入到PostgreSQL数据库: $db_name"
    echo "文件: $file"
    
    # 检查容器是否运行
    if ! docker ps --filter "name=$container_name" --filter "status=running" | grep -q "$container_name"; then
        echo "错误：PostgreSQL容器 $container_name 未运行"
        echo "请先启动Docker容器: docker-compose up -d postgres"
        return 1
    fi
    
    # 处理不同格式的文件
    if [[ "$file" == *.zip ]]; then
        echo "解压ZIP文件..."
        mkdir -p "$TEMP_DIR"
        unzip -o "$file" -d "$TEMP_DIR"
        
        # 查找SQL文件
        sql_file=$(find "$TEMP_DIR" -name "*.sql" | head -1)
        if [ -z "$sql_file" ]; then
            echo "错误：ZIP文件中未找到SQL文件"
            rm -rf "$TEMP_DIR"
            return 1
        fi
        
        echo "使用解压出的文件: $(basename $sql_file)"
        file="$sql_file"
    fi
    
    # 确保数据库存在
    echo "确保数据库 $db_name 存在..."
    docker exec "$container_name" psql -U dify -d postgres -c "SELECT 1 FROM pg_database WHERE datname='$db_name'" | grep -q 1 || \
    docker exec "$container_name" psql -U dify -d postgres -c "CREATE DATABASE \"$db_name\";"
    
    # 导入数据
    echo "开始导入数据..."
    docker exec -i "$container_name" psql -U dify -d "$db_name" < "$file"
    
    if [ $? -eq 0 ]; then
        echo "PostgreSQL数据导入成功！"
    else
        echo "PostgreSQL数据导入失败！"
        return 1
    fi
    
    # 清理临时文件
    if [ -d "$TEMP_DIR" ]; then
        rm -rf "$TEMP_DIR"
    fi
}

# 列出可用的数据文件
list_data_files() {
    echo "可用的数据文件："
    echo "=================="
    
    if [ ! -d "$DATA_DIR" ]; then
        echo "数据目录不存在: $DATA_DIR"
        return 1
    fi
    
    local count=0
    for file in "$DATA_DIR"/*; do
        if [ -f "$file" ]; then
            filename=$(basename "$file")
            # 从文件名提取数据库名
            db_name=$(echo "$filename" | cut -d'_' -f1)
            
            # 获取文件大小
            file_size=$(stat -f%z "$file" 2>/dev/null || stat -c%s "$file" 2>/dev/null || echo 0)
            size_mb=$((file_size / 1024 / 1024))
            
            echo "[$((++count))] $filename"
            echo "    数据库: $db_name"
            echo "    大小: ${size_mb}MB"
            echo "    路径: $file"
            
            # 判断数据库类型
            if echo "$filename" | grep -q "mysql"; then
                echo "    类型: MySQL"
            elif echo "$filename" | grep -q "pgsql"; then
                echo "    类型: PostgreSQL"
            else
                echo "    类型: 自动检测"
            fi
            echo ""
        fi
    done
    
    if [ $count -eq 0 ]; then
        echo "未找到数据文件"
        echo "请将数据文件放置在: $DATA_DIR"
    fi
}

# 自动检测并导入
auto_import() {
    local file="$1"
    local db_name="$2"
    
    echo "自动检测数据库类型..."
    
    # 如果是ZIP文件，先解压检查内容
    local check_file="$file"
    if [[ "$file" == *.zip ]]; then
        mkdir -p "$TEMP_DIR"
        unzip -o "$file" -d "$TEMP_DIR"
        check_file=$(find "$TEMP_DIR" -name "*.sql" | head -1)
        
        if [ -z "$check_file" ]; then
            echo "错误：ZIP文件中未找到SQL文件"
            rm -rf "$TEMP_DIR"
            return 1
        fi
    fi
    
    # 检查文件内容判断数据库类型
    if grep -q "PostgreSQL\|CREATE EXTENSION\|pg_" "$check_file" 2>/dev/null; then
        echo "检测到PostgreSQL格式"
        import_postgres "$file" "$db_name"
    else
        echo "检测到MySQL格式"
        import_mysql "$file" "$db_name"
    fi
    
    # 清理临时文件
    if [ -d "$TEMP_DIR" ]; then
        rm -rf "$TEMP_DIR"
    fi
}

# 显示使用说明
show_usage() {
    echo "用法: $0 [选项]"
    echo ""
    echo "选项:"
    echo "  -f, --file FILE         指定要导入的文件"
    echo "  -d, --database DB_NAME  指定目标数据库名（可选，默认从文件名提取）"
    echo "  -m, --mysql             强制使用MySQL导入"
    echo "  -p, --postgres          强制使用PostgreSQL导入"
    echo "  -l, --list              列出所有可用的数据文件"
    echo "  -h, --help              显示此帮助信息"
    echo ""
    echo "示例:"
    echo "  $0 --list                                     # 列出可用文件"
    echo "  $0 --file data/pal-server_backup.sql         # 自动检测并导入"
    echo "  $0 --file data/dify_backup.sql --postgres    # 强制使用PostgreSQL导入"
    echo "  $0 --file data/backup.zip --database mydb    # 导入到指定数据库"
}

# 参数解析
FILE=""
DATABASE=""
FORCE_TYPE=""

while [[ $# -gt 0 ]]; do
    case $1 in
        -f|--file)
            FILE="$2"
            shift 2
            ;;
        -d|--database)
            DATABASE="$2"
            shift 2
            ;;
        -m|--mysql)
            FORCE_TYPE="mysql"
            shift
            ;;
        -p|--postgres)
            FORCE_TYPE="postgres"
            shift
            ;;
        -l|--list)
            list_data_files
            exit 0
            ;;
        -h|--help)
            show_usage
            exit 0
            ;;
        *)
            echo "错误：未知选项 $1"
            show_usage
            exit 1
            ;;
    esac
done

# 如果没有指定文件，显示可用文件列表
if [ -z "$FILE" ]; then
    echo "未指定文件，显示可用文件列表："
    echo ""
    list_data_files
    echo ""
    echo "使用 --file 选项指定要导入的文件"
    exit 1
fi

# 检查文件是否存在
if [ ! -f "$FILE" ]; then
    # 尝试在data目录中查找
    if [ -f "$DATA_DIR/$FILE" ]; then
        FILE="$DATA_DIR/$FILE"
    else
        echo "错误：文件不存在: $FILE"
        exit 1
    fi
fi

# 如果未指定数据库名，从文件名提取
if [ -z "$DATABASE" ]; then
    filename=$(basename "$FILE")
    DATABASE=$(echo "$filename" | cut -d'_' -f1)
    echo "从文件名提取数据库名: $DATABASE"
fi

# 执行导入
echo "开始导入..."
echo "文件: $FILE"
echo "数据库: $DATABASE"
echo "强制类型: ${FORCE_TYPE:-自动检测}"
echo ""

case "$FORCE_TYPE" in
    mysql)
        import_mysql "$FILE" "$DATABASE"
        ;;
    postgres)
        import_postgres "$FILE" "$DATABASE"
        ;;
    *)
        auto_import "$FILE" "$DATABASE"
        ;;
esac

echo "=== 导入完成 ===" 