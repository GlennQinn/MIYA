-- 为 storybook 表添加 is_image 字段
-- 执行时间: 2025-01-06

USE pal_server;

-- 添加 is_image 字段，默认值为 true（向后兼容，现有数据都是图片）
ALTER TABLE storybook 
ADD COLUMN is_image BOOLEAN NOT NULL DEFAULT TRUE COMMENT '是否为图片文件（true: 图片, false: PDF等其他文件）';

-- 验证字段添加成功
DESCRIBE storybook; 