package fun.myia.pal.server.controller;

import cn.binarywang.wx.miniapp.api.WxMaService;
import cn.binarywang.wx.miniapp.bean.WxMaJscode2SessionResult;
import cn.binarywang.wx.miniapp.bean.WxMaPhoneNumberInfo;
import cn.binarywang.wx.miniapp.bean.WxMaUserInfo;
import cn.binarywang.wx.miniapp.util.WxMaConfigHolder;
import fun.myia.pal.server.dto.WxUserUpdateRequest;
import fun.myia.pal.server.entity.WxUserInfo;
import fun.myia.pal.server.service.WxUserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.error.WxErrorException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 微信小程序用户接口
 *
 * @author <a href="https://github.com/binarywang">Binary Wang</a>
 */
@RestController
@AllArgsConstructor
@Slf4j
@RequestMapping("/wx/user/{appid}")
public class WxMaUserController {
    private final WxMaService wxMaService;
    private final WxUserService wxUserService;

    /**
     * 登陆接口
     */
    @GetMapping("/login")
    public WxMaJscode2SessionResult login(@PathVariable String appid, @NotEmpty String code) throws WxErrorException {

        if (!wxMaService.switchover(appid)) {
            throw new IllegalArgumentException(String.format("未找到对应appid=[%s]的配置，请核实！", appid));
        }
        try {
            WxMaJscode2SessionResult session = wxMaService.getUserService().getSessionInfo(code);
            //TODO 可以增加自己的逻辑，关联业务相关数据
            return session;
        } finally {
            WxMaConfigHolder.remove();//清理ThreadLocal
        }
    }

    /**
     * <pre>
     * 获取用户信息接口
     * </pre>
     */
    @GetMapping("/info")
    public WxMaUserInfo info(@PathVariable String appid, String sessionKey,
                             String signature, String rawData, String encryptedData, String iv) {
        // 解密用户信息
        WxMaUserInfo userInfo = wxMaService.getUserService().getUserInfo(sessionKey, encryptedData, iv);
        WxMaConfigHolder.remove();//清理ThreadLocal
        return userInfo;
    }

    /**
     * <pre>
     * 获取用户绑定手机号信息
     * </pre>
     */
    @GetMapping("/phone")
    public WxMaPhoneNumberInfo phone(@PathVariable String appid, String sessionKey, String signature,
                                     String rawData, String encryptedData, String iv) {

        // 解密
        WxMaPhoneNumberInfo phoneNoInfo = wxMaService.getUserService().getPhoneNoInfo(sessionKey, encryptedData, iv);
        WxMaConfigHolder.remove();//清理ThreadLocal
        return phoneNoInfo;
    }


    @PutMapping("/update")
    @PostMapping("/update")
    @Operation(summary = "更新或创建微信用户信息", 
               description = "根据微信openid更新用户信息，如果用户不存在则自动创建新用户。" +
                           "支持首次登录用户的自动注册功能。")
    public ResponseEntity<WxUserInfo> updateWxUserInfo(
            @RequestBody WxUserUpdateRequest updateRequest) throws Exception {
        WxUserInfo updatedUser = wxUserService.updateWxUserInfo(updateRequest.getOpenid(), updateRequest);
        return ResponseEntity.ok(updatedUser);
    }

}