package fun.myia.pal.server.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import fun.myia.pal.server.dto.WxUserUpdateRequest;
import fun.myia.pal.server.entity.WxUserInfo;
import fun.myia.pal.server.repository.UserInfoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@Slf4j
public class WxUserServiceImpl implements WxUserService {

    private final UserInfoRepository userInfoRepository;

    @Autowired
    public WxUserServiceImpl(UserInfoRepository userInfoRepository) {
        this.userInfoRepository = userInfoRepository;
    }

    @Override
    public WxUserInfo updateWxUserInfo(String wechatId, WxUserUpdateRequest updateRequest) throws Exception {
        // 参数校验
        if (wechatId == null || wechatId.isEmpty()) {
            log.error("wechatId参数为空");
            throw new IllegalArgumentException("wechatId must not be null or empty");
        }
        if (updateRequest == null) {
            log.error("updateRequest参数为空");
            throw new IllegalArgumentException("updateRequest must not be null");
        }

        log.info("开始处理微信用户信息更新/创建 - wechatId: {}, nickName: {}", 
            wechatId, updateRequest.getNickName());

        try {
        // 查询用户信息
            Optional<WxUserInfo> existingUserOpt = userInfoRepository.findByWechatId(wechatId);
            
            WxUserInfo userInfo;
            boolean isNewUser = false;
            
            if (existingUserOpt.isPresent()) {
                // 用户存在，更新用户信息
                userInfo = existingUserOpt.get();
                log.info("找到现有用户 - id: {}, wechatId: {}, 执行更新操作", 
                    userInfo.getId(), wechatId);
                
                // 更新用户信息，忽略空值
                BeanUtil.copyProperties(updateRequest, userInfo, false, 
                    CopyOptions.create().setIgnoreNullValue(true).setIgnoreError(true));
            } else {
                // 用户不存在，创建新用户
                isNewUser = true;
                log.info("用户不存在，创建新用户 - wechatId: {}", wechatId);
                
                userInfo = new WxUserInfo();
                
                // 设置必填字段
                userInfo.setWechatId(wechatId);
                userInfo.setOpenid(updateRequest.getOpenid());

                // 复制其他字段
                BeanUtil.copyProperties(updateRequest, userInfo, false, 
                    CopyOptions.create().setIgnoreNullValue(true).setIgnoreError(true));

                // 如果没有设置用户名，使用昵称作为用户名
                if (userInfo.getUsername() == null && updateRequest.getNickName() != null) {
                    userInfo.setUsername(updateRequest.getNickName());
                }
                
                log.info("新用户信息准备完成 - wechatId: {}, nickName: {}, username: {}", 
                    userInfo.getWechatId(), userInfo.getNickName(), userInfo.getUsername());
            }

            // 保存用户信息
            WxUserInfo savedUser = userInfoRepository.save(userInfo);
            
            if (isNewUser) {
                log.info("新用户创建成功 - id: {}, wechatId: {}, nickName: {}", 
                    savedUser.getId(), savedUser.getWechatId(), savedUser.getNickName());
            } else {
                log.info("用户信息更新成功 - id: {}, wechatId: {}, nickName: {}", 
                    savedUser.getId(), savedUser.getWechatId(), savedUser.getNickName());
            }
            
            return savedUser;
            
        } catch (Exception e) {
            log.error("处理微信用户信息时发生异常 - wechatId: {}, error: {}", wechatId, e.getMessage(), e);
            throw new Exception("处理微信用户信息失败: " + e.getMessage(), e);
        }
    }
} 