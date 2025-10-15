-- 添加性格标签字段
ALTER TABLE `pal-server`.child_info ADD COLUMN personality_traits TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '性格标签，多个标签用逗号分隔';

-- 添加兴趣爱好字段
ALTER TABLE `pal-server`.child_info ADD COLUMN hobbies TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '兴趣爱好，多个爱好用逗号分隔';

