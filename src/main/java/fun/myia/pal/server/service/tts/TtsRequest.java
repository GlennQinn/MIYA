package fun.myia.pal.server.service.tts;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class TtsRequest {
    public static final String APP_ID = "xxxx";
    public static final String CLUSTER = "xxxx";
    @Builder.Default
    private App app = App.builder().build();
    @Builder.Default
    private User user = User.builder().build();
    @Builder.Default
    private Audio audio = Audio.builder().build();
    @Builder.Default
    private Request request = Request.builder().build();

    @Data
    @Builder
    static public class App {
        private String appid = APP_ID;
        private String token = "access_token"; // 目前未生效，填写默认值：access_token
        private String cluster = CLUSTER;
    }

    @Data
    @Builder
    static public class User {
        private String uid = "388808087185088"; // 目前未生效，填写一个默认值就可以

    }

    @Data
    @Builder
    static public class Audio {
        @Builder.Default
        private String voice_type = "BV001";
        @Builder.Default
        private String encoding = "mp3";
        @Builder.Default
        private float speed_ratio = 1.0F;
        @Builder.Default
        private float volume_ratio = 10;
        @Builder.Default
        private float pitch_ratio = 10;
        @Builder.Default
        private String emotion = "happy";
    }

    @Data
    static @Builder
    public class Request {
        @Builder.Default
        private String reqid = UUID.randomUUID().toString();

        private String text;
        @Builder.Default
        private String text_type = "plain";
        @Builder.Default
        private String operation = "query";
    }
}