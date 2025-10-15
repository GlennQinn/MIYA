-- 修复 storybook 表的 status 字段类型
-- 确保与Java代码中的Integer类型一致
-- 执行时间: 2025-06-26

USE pal_server;

-- 检查当前status字段的类型
SELECT COLUMN_NAME, DATA_TYPE, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT 
FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = 'pal_server' 
  AND TABLE_NAME = 'storybook' 
  AND COLUMN_NAME = 'status';

-- 如果status字段存在且不是INT类型，则修改为INT类型
-- 此SQL会确保字段类型为INT，默认值为0，表示正常状态
ALTER TABLE storybook 
MODIFY COLUMN status INT NOT NULL DEFAULT 0 COMMENT '绘本状态（0: 正常, 1: 已删除）';

-- 验证修改结果
SELECT COLUMN_NAME, DATA_TYPE, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT 
FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_SCHEMA = 'pal_server' 
  AND TABLE_NAME = 'storybook' 
  AND COLUMN_NAME = 'status';

-- 验证数据完整性：检查是否有非法状态值
SELECT status, COUNT(*) as count 
FROM storybook 
GROUP BY status 
ORDER BY status;

-- 说明：
-- 0: 正常状态（可见）
-- 1: 已删除状态（逻辑删除，不可见） 