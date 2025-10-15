-- 为绘本表添加AI识别相关字段
-- 添加时间：2025-01-17
-- 目的：支持Dify LLM异步识别绘本内容

ALTER TABLE storybook ADD COLUMN story TEXT COMMENT '绘本文字部分的完整内容（由AI识别）';
ALTER TABLE storybook ADD COLUMN questions TEXT COMMENT '可以跟用户交流的3个问题（由AI生成）'; 