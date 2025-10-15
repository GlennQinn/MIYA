package fun.myia.pal.server.controller;

import fun.myia.pal.server.handler.ImageHandler;
import fun.myia.pal.server.handler.MsgHandler;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.api.WxConsts;
import me.chanjar.weixin.mp.api.WxMpMessageRouter;
import me.chanjar.weixin.mp.api.WxMpService;
import me.chanjar.weixin.mp.bean.message.WxMpXmlMessage;
import me.chanjar.weixin.mp.bean.message.WxMpXmlOutMessage;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;


import static me.chanjar.weixin.common.api.WxConsts.XmlMsgType.*;
import static me.chanjar.weixin.mp.constant.WxMpEventConstants.CustomerService.KF_SWITCH_SESSION;
import static me.chanjar.weixin.mp.constant.WxMpEventConstants.POI_CHECK_NOTIFY;

/**
 * Created by iforgetyou on 2019/11/12.
 * Desc:
 */
@RestController
@Slf4j
@RequestMapping(value = {"weixin"})
public class WeixinController {
    @Value("${custom.weixin.check:false}")
    boolean checkSignature;

    @Autowired
    private WxMpService wxMpService;

    WxMpMessageRouter wxMpMessageRouter;

    @Autowired
    MsgHandler msgHandler;
    @Autowired
    ImageHandler imageHandler;

    @PostConstruct
    public void init() {
        wxMpMessageRouter = new WxMpMessageRouter(wxMpService);
        wxMpMessageRouter.rule().async(true).msgType(TEXT).handler(this.msgHandler).end();
        wxMpMessageRouter.rule().async(true).msgType(IMAGE).handler(imageHandler).end();
    }

    @RequestMapping(value = "/{appid}", method = {RequestMethod.POST, RequestMethod.GET})
    @ResponseBody
    public String service(@PathVariable String appid, @RequestBody(required = false) String msgText, @RequestParam() String timestamp, @RequestParam() String nonce, @RequestParam() String signature, @RequestParam(required = false) String echostr, @RequestParam(required = false, name = "msg_signature") String msgSignature, @RequestParam(required = false, name = "encrypt_type", defaultValue = "raw") String encryptType) {

        if (!this.wxMpService.switchover(appid)) {
            throw new IllegalArgumentException(String.format("未找到对应appid=[%s]的配置，请核实！", appid));
        }
        WxMpAppIdHolder.set(appid);

        WxMpXmlMessage inMessage = null;
        WxMpXmlOutMessage outMessage = null;
        String msgType = "";
        try {
            if (checkSignature && !wxMpService.checkSignature(timestamp, nonce, signature)) {
                // 消息签名不正确，说明不是公众平台发过来的消息
                log.warn("非法请求:{},{},{}", timestamp, nonce, signature);
                return "非法请求";
            }
            if (StringUtils.isNotBlank(echostr)) {
                // 说明是一个仅仅用来验证的请求，回显echostr
                return echostr;
            }

            // 请求解析
            if ("raw".equals(encryptType)) {
                // 明文传输的消息
                inMessage = WxMpXmlMessage.fromXml(msgText);
            }
            if ("aes".equals(encryptType)) {
                // 是aes加密的消息WxMpRedisConfigImpl
                inMessage = WxMpXmlMessage.fromEncryptedXml(msgText, wxMpService.getWxMpConfigStorage(), timestamp, nonce, msgSignature);
            }
            msgType = inMessage.getMsgType();
            outMessage = wxMpMessageRouter.route(inMessage);

            // 响应处理
            if (outMessage != null) {
                switch (encryptType) {
                    case "aes":
                        return outMessage.toEncryptedXml(wxMpService.getWxMpConfigStorage());
                    case "raw":
                        return outMessage.toXml();
                    default:
                }
            }
            return "";
        } finally {
            // 统一日志切面会记录请求和响应信息
        }

    }

}
