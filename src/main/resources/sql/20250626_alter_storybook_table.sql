-- 修改绘本表字段名，与 BaseEntity 保持一致
-- 将 created_at 改为 create_time，updated_at 改为 update_time

ALTER TABLE `storybook` 
CHANGE COLUMN `created_at` `create_time` datetime(6) DEFAULT CURRENT_TIMESTAMP(6) COMMENT '创建时间';

ALTER TABLE `storybook` 
CHANGE COLUMN `updated_at` `update_time` datetime(6) DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT '更新时间'; 