#!/bin/bash

# 数据库初始化脚本
# 自动导入 src/main/resources/sql/data 目录下的数据文件
# 文件名格式：{database_name}_*.sql 或 {database_name}_*.sql.zip

set -e

echo "=== 开始数据库初始化 ==="

# 定义目录
DATA_DIR="/docker-entrypoint-initdb.d/data"
TEMP_DIR="/tmp/db_init"

# 创建临时目录
mkdir -p "$TEMP_DIR"

# 如果data目录存在且不为空
if [ -d "$DATA_DIR" ] && [ "$(ls -A $DATA_DIR)" ]; then
    echo "发现数据文件，开始处理..."
    
    # 处理所有数据文件
    for file in "$DATA_DIR"/*; do
        if [ -f "$file" ]; then
            filename=$(basename "$file")
            echo "处理文件: $filename"
            
            # 从文件名提取数据库名 (取第一个下划线前的部分)
            db_name=$(echo "$filename" | cut -d'_' -f1)
            echo "目标数据库: $db_name"
            
            # 处理不同类型的文件
            case "$filename" in
                *.sql.zip)
                    echo "解压ZIP文件: $filename"
                    unzip -q "$file" -d "$TEMP_DIR"
                    # 查找解压出的SQL文件
                    for sql_file in "$TEMP_DIR"/*.sql; do
                        if [ -f "$sql_file" ]; then
                            echo "导入SQL文件到数据库 $db_name: $(basename $sql_file)"
                            import_sql_file "$sql_file" "$db_name"
                        fi
                    done
                    # 清理临时文件
                    rm -f "$TEMP_DIR"/*.sql
                    ;;
                *.sql)
                    echo "导入SQL文件到数据库 $db_name: $filename"
                    import_sql_file "$file" "$db_name"
                    ;;
                *)
                    echo "跳过不支持的文件: $filename"
                    ;;
            esac
        fi
    done
else
    echo "未找到数据文件或data目录为空"
fi

echo "=== 数据库初始化完成 ==="

# 导入SQL文件的函数
import_sql_file() {
    local file="$1"
    local database="$2"
    
    # 检测文件内容判断数据库类型
    if grep -q "PostgreSQL\|CREATE EXTENSION\|pg_" "$file"; then
        echo "检测到PostgreSQL格式，导入到PostgreSQL数据库"
        if command -v psql >/dev/null 2>&1; then
            PGPASSWORD="$POSTGRES_PASSWORD" psql -h localhost -U "$POSTGRES_USER" -d "$database" -f "$file"
        else
            echo "警告：psql命令不可用，跳过PostgreSQL文件"
        fi
    else
        echo "默认为MySQL格式，导入到MySQL数据库"
        if command -v mysql >/dev/null 2>&1; then
            mysql -h localhost -u root -p"$MYSQL_ROOT_PASSWORD" "$database" < "$file"
        else
            echo "警告：mysql命令不可用，跳过MySQL文件"
        fi
    fi
} 