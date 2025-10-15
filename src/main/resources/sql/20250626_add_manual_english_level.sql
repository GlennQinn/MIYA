-- 添加手动评估结果字段
ALTER TABLE child_info ADD COLUMN manual_english_level TEXT COMMENT '手动设置的英语评级结果';
ALTER TABLE child_info ADD COLUMN `accompany_time` bigint DEFAULT '0' COMMENT '陪伴总时长';