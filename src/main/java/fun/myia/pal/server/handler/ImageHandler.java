package fun.myia.pal.server.handler;

import fun.myia.pal.server.service.DifyLLM;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.session.WxSession;
import me.chanjar.weixin.common.session.WxSessionManager;
import me.chanjar.weixin.mp.api.WxMpService;
import me.chanjar.weixin.mp.bean.message.WxMpXmlMessage;
import me.chanjar.weixin.mp.bean.message.WxMpXmlOutMessage;
import me.chanjar.weixin.mp.bean.message.WxMpXmlOutTextMessage;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import static me.chanjar.weixin.common.api.WxConsts.XmlMsgType;

/**
 * @author <a href="https://github.com/binarywang">Binary Wang</a>
 * <p>
 * 图片处理器
 */
@Component
@Slf4j
public class ImageHandler extends AbstractHandler {
    @Autowired
    RedisTemplate<String, String> redisTemplate;

    @Override
    public WxMpXmlOutMessage handle(WxMpXmlMessage wxMessage,
                                    Map<String, Object> context, WxMpService weixinService,
                                    WxSessionManager sessionManager) {

        // 解析图片地址，缓存
        String imageUrl = wxMessage.getPicUrl();
        log.info("图片地址：{}", imageUrl);
        String images = redisTemplate.opsForValue().get(wxMessage.getToUser() + "_imageUrl");

        images = images == null ? imageUrl : images + "," + imageUrl;
        redisTemplate.opsForValue().set(wxMessage.getToUser() + "_imageUrl", images, 3, TimeUnit.MINUTES);

        return null;

    }

}
