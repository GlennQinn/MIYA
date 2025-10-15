package fun.myia.pal.server.handler;

import fun.myia.pal.server.service.DifyLLM;
import fun.myia.pal.server.service.tts.TTSResponse;
import fun.myia.pal.server.service.tts.TtsRequest;
import fun.myia.pal.server.service.tts.VolcClient;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.bean.result.WxMediaUploadResult;
import me.chanjar.weixin.common.error.WxErrorException;
import me.chanjar.weixin.common.session.WxSession;
import me.chanjar.weixin.common.session.WxSessionManager;
import me.chanjar.weixin.mp.api.WxMpService;
import me.chanjar.weixin.mp.bean.kefu.WxMpKefuMessage;
import me.chanjar.weixin.mp.bean.message.WxMpXmlMessage;
import me.chanjar.weixin.mp.bean.message.WxMpXmlOutMessage;
import me.chanjar.weixin.mp.bean.message.WxMpXmlOutTextMessage;
import me.chanjar.weixin.mp.bean.message.WxMpXmlOutVoiceMessage;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.*;

import static me.chanjar.weixin.common.api.WxConsts.XmlMsgType;

/**
 * @author <a href="https://github.com/binarywang">Binary Wang</a>
 */
@Component
@Slf4j
public class MsgHandler extends AbstractHandler {
    @Autowired
    DifyLLM difyLLM;
    @Autowired
    RedisTemplate<String, String> redisTemplate;
    @Autowired
    VolcClient volcClient;
    @Value("${custom.tts.volcengine.token}")
    String token;
    @Value("${custom.tts.volcengine.appid}")
    String appid;
    @Value("${custom.tts.volcengine.voice_type}")
    String voiceType;
    @Value("${custom.llm.dify.apiKey}")
    String apiKey;

    @Value("${custom.llm.dify.mem0ApiKey}")
    String mem0ApiKey;

    @Override
    public WxMpXmlOutMessage handle(WxMpXmlMessage wxMessage, Map<String, Object> context, WxMpService weixinService, WxSessionManager sessionManager) {

        if (!wxMessage.getMsgType().equals(XmlMsgType.EVENT)) {
            //TODO 可以选择将消息保存到本地
        }


        String content = wxMessage.getContent();
        if (!wxMessage.getMsgType().equals(XmlMsgType.VOICE)) {
            // todo 语音转文字
        }

        List<String> files = new ArrayList<>();
        // 所有图片送大模型理解
        String imageUrls = redisTemplate.opsForValue().getAndDelete(wxMessage.getToUser() + "_imageUrl");
        if (StringUtils.isNotEmpty(imageUrls)) {
            files = List.of(imageUrls.split(","));
        }


        // 根据是否有文件决定使用哪个API
        String selectedApiKey;
        if (files.isEmpty()) {
            // 纯文本对话，使用mem0ApiKey获得记忆增强
            selectedApiKey = mem0ApiKey;
            log.info("用户 {} 发送纯文本消息，使用mem0记忆增强", wxMessage.getFromUser());
        } else {
            // 有图片/文件，使用普通apiKey保持文件处理能力
            selectedApiKey = apiKey;
            log.info("用户 {} 发送包含 {} 个文件的消息，使用普通接口", wxMessage.getFromUser(), files.size());
        }

        String resp = difyLLM.chat(wxMessage.getContent(), wxMessage.getFromUser(), files, selectedApiKey);
        WxMpXmlOutTextMessage result = WxMpXmlOutMessage.TEXT().content(resp).fromUser(wxMessage.getToUser()).toUser(wxMessage.getFromUser()).build();


        // 文字版本回复
        WxMpKefuMessage kefuMsg = WxMpKefuMessage.TEXT().toUser(wxMessage.getFromUser()).content(resp).build();
        try {
            weixinService.getKefuService().sendKefuMessage(kefuMsg);
        } catch (WxErrorException e) {
            log.error("Error sending message to user: {}", wxMessage.getFromUser(), e);
        }


        TtsRequest req = TtsRequest.builder().request(TtsRequest.Request.builder().text(resp).build()).app(TtsRequest.App.builder().appid(appid).cluster("volcano_tts").build()).audio(TtsRequest.Audio.builder().voice_type(voiceType).encoding("mp3").build()).user(TtsRequest.User.builder().uid(wxMessage.getToUser()).build()).build();
        TTSResponse ttsResponse = volcClient.tts(token, req);
        if (ttsResponse.getCode() == 3000) {
            // 返回音频
            // 上传音频到微信
            try {
                WxMediaUploadResult wxMediaUploadResult = weixinService.getMaterialService().mediaUpload("voice", "mp3", base64ToInputStream(ttsResponse.getData()));
                WxMpKefuMessage voice = WxMpKefuMessage.VOICE().toUser(wxMessage.getFromUser()).mediaId(wxMediaUploadResult.getMediaId()).build();
                weixinService.getKefuService().sendKefuMessage(voice);
                // 发送语音客服消息
            } catch (WxErrorException e) {
                log.error("Error sending message to user: {}", wxMessage.getFromUser(), e);
            }
        }

        return result;

    }


    /**
     * base64转inputStream流
     *
     * @param base64string
     * @return
     */
    private InputStream base64ToInputStream(String base64str) {
        ByteArrayInputStream stream = null;
        try {
            byte[] bytes = Base64.getDecoder().decode(base64str);
            stream = new ByteArrayInputStream(bytes);
        } catch (Exception e) {
            // TODO: handle exception
        }
        return stream;
    }

}
