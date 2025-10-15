-- 添加微信ID字段
ALTER TABLE `pal-server`.child_info ADD COLUMN wechat_id VARCHAR(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '关联的微信账号ID';

-- 添加唯一索引
ALTER TABLE `pal-server`.child_info ADD UNIQUE INDEX idx_wechat_id (wechat_id);
 
-- 更新现有数据，从 parent_id 关联的 user_info 表中获取 wechat_id
UPDATE `pal-server`.child_info c
INNER JOIN `pal-server`.user_info u ON c.parent_id = u.id
SET c.wechat_id = u.wechat_id
WHERE c.wechat_id IS NULL; 