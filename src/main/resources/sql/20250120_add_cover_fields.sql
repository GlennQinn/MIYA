-- 为storybook表添加封面相关字段
-- 执行日期: 2025-01-20

-- 添加封面URL字段
ALTER TABLE storybook ADD COLUMN cover_url VARCHAR(500) COMMENT '绘本封面URL(PDF第一页图片)';

-- 添加封面生成状态字段
ALTER TABLE storybook ADD COLUMN cover_generated TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已生成封面(0:未生成，1:已生成)';

-- 为cover_url字段添加索引（可选，提高查询性能）
CREATE INDEX idx_storybook_cover_url ON storybook(cover_url);

-- 为cover_generated字段添加索引（可选，提高查询性能）
CREATE INDEX idx_storybook_cover_generated ON storybook(cover_generated);
