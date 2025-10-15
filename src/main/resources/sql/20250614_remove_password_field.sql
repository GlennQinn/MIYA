-- 删除微信用户表中的密码字段
-- 微信用户通过openid进行身份验证，不需要密码字段

-- 删除password字段
ALTER TABLE `pal-server`.user_info DROP COLUMN password;
 
-- 添加注释说明此次修改
-- 此修改移除了微信用户的密码字段，因为微信用户通过微信授权登录，不需要传统的用户名密码认证方式 