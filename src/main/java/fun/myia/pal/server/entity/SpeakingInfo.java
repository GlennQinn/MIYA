package fun.myia.pal.server.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@Builder
@Data
public class SpeakingInfo {

    private Long wordNumber;

    private Long duration;


    public SpeakingInfo() {
        this.wordNumber = 0L;
        this.duration = 0L;
    }
}
