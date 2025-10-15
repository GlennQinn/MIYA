#!/bin/bash

# 更新 storybook 表结构脚本
# 将字段名从 created_at/updated_at 改为 create_time/update_time

set -e

echo "=== 开始更新 storybook 表结构 ==="

# 数据库连接配置
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-3306}"
DB_USER="${DB_USER:-root}"
DB_PASSWORD="${DB_PASSWORD:-root123}"
DB_NAME="${DB_NAME:-pal_server}"

# 检查表是否存在
echo "检查 storybook 表是否存在..."
TABLE_EXISTS=$(mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p"$DB_PASSWORD" -D "$DB_NAME" -e "SHOW TABLES LIKE 'storybook';" | wc -l)

if [ "$TABLE_EXISTS" -gt 1 ]; then
    echo "发现 storybook 表，开始更新字段结构..."
    
    # 检查是否有 created_at 字段
    CREATED_AT_EXISTS=$(mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p"$DB_PASSWORD" -D "$DB_NAME" -e "SHOW COLUMNS FROM storybook LIKE 'created_at';" | wc -l)
    
    if [ "$CREATED_AT_EXISTS" -gt 1 ]; then
        echo "将 created_at 字段重命名为 create_time..."
        mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p"$DB_PASSWORD" -D "$DB_NAME" -e "
            ALTER TABLE storybook 
            CHANGE COLUMN created_at create_time datetime(6) DEFAULT CURRENT_TIMESTAMP(6) COMMENT '创建时间';
        "
    else
        echo "created_at 字段不存在，跳过..."
    fi
    
    # 检查是否有 updated_at 字段
    UPDATED_AT_EXISTS=$(mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p"$DB_PASSWORD" -D "$DB_NAME" -e "SHOW COLUMNS FROM storybook LIKE 'updated_at';" | wc -l)
    
    if [ "$UPDATED_AT_EXISTS" -gt 1 ]; then
        echo "将 updated_at 字段重命名为 update_time..."
        mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p"$DB_PASSWORD" -D "$DB_NAME" -e "
            ALTER TABLE storybook 
            CHANGE COLUMN updated_at update_time datetime(6) DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT '更新时间';
        "
    else
        echo "updated_at 字段不存在，跳过..."
    fi
    
    echo "storybook 表结构更新完成！"
else
    echo "storybook 表不存在，无需更新"
fi

echo "=== storybook 表结构更新完成 ===" 