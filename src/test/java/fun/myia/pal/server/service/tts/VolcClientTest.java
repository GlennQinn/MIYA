package fun.myia.pal.server.service.tts;

import com.alibaba.fastjson2.JSON;
import io.github.pigmesh.ai.volcengine.tts.core.VolcengineTtsService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
class VolcClientTest {
    @Autowired
    VolcClient volcClient;
    @Autowired
    private VolcengineTtsService volcengineTtsService;

    @Test
    public void test() throws IOException {
        TtsRequest req = TtsRequest.builder().request(TtsRequest.Request.builder().text("你好，我是小美").build())
                .app(TtsRequest.App.builder()
                        .appid("3397436744")
                        .cluster("volcano_tts")
                        .build())
                .audio(TtsRequest.Audio.builder()
                        .voice_type("zh_female_wanqudashu_moon_bigtts")
                        .encoding("wav")
                        .build())
                .user(TtsRequest.User.builder().uid("fda").build())
                .build();
        TTSResponse result = volcClient.tts("Bearer;" + "OIGi01bbR3l5NsRl5HxWCXte2ICZfene", req);
        log.info("result: {}", result.toString());
//
//        String s = volcengineTtsService.synthesizeVoice("你好");
//        log.info("result: {}", JSON.toJSONString(s));
    }

}