package fun.myia.pal.server.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChildInfoView {
    private String nickname;
    private String poi;
    private String englishLevel;
    private String manualEnglishLevel;
    private boolean hasManualAssessment;
}
