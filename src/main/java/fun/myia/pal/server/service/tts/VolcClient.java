package fun.myia.pal.server.service.tts;

import feign.Headers;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.web.bind.annotation.*;

/**
 *
 */
@FeignClient(value = "volcengine-tts", url = "${custom.tts.volcengine.url:https://openspeech.bytedance.com/api/v1}")
public interface VolcClient {

    @PostMapping(value = "/tts", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    TTSResponse tts(
            @RequestHeader("Authorization") String token,
            @RequestBody TtsRequest req);
}
