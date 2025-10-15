package fun.myia.pal.server.service;

import fun.myia.pal.server.dto.WxUserUpdateRequest;
import fun.myia.pal.server.entity.WxUserInfo;

public interface WxUserService {
    
    /**
     * 更新或创建微信用户信息
     * 
     * 业务逻辑：
     * 1. 如果用户已存在：更新用户信息（忽略空值）
     * 2. 如果用户不存在：创建新用户
     *    - 设置wechatId和openid
     *    - 如果没有用户名，使用昵称作为用户名
     *    - 复制其他用户信息字段
     * 
     * @param wechatId 微信ID，用于查找或创建用户
     * @param updateRequest 用户信息更新请求，包含要更新的字段
     * @return 更新或创建后的用户信息
     * @throws Exception 参数校验失败或数据库操作异常
     */
    WxUserInfo updateWxUserInfo(String wechatId, WxUserUpdateRequest updateRequest) throws Exception;
} 