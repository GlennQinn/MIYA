/**
 * Copyright 2025 bejson.com
 */
package fun.myia.pal.server.entity;

import com.alibaba.fastjson.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * Auto-generated: 2025-05-18 8:8:23
 *
 * @author bejson.com (i@bejson.com)
 * @website http://www.bejson.com/java2pojo/
 *
 * 参考协议文档
 * https://cloud.tencent.com/document/product/1093/48982
 */
@Data
public class AsrResult {

    /**
     * 识别结果类型：
     * 0：一段话开始识别
     * 1：一段话识别中，voice_text_str 为非稳态结果(该段识别结果还可能变化)
     * 2：一段话识别结束，voice_text_str 为稳态结果(该段识别结果不再变化)
     * 根据发送的音频情况，识别过程中可能返回的 slice_type 序列有：
     * 0-1-2：一段话开始识别、识别中(可能有多次1返回)、识别结束
     * 0-2：一段话开始识别、识别结束
     * 2：直接返回一段话完整的识别结果
     */
    @JSONField(name = "start_time")
    @JsonProperty( "start_time")
    private int startTime;
    @JSONField(name = "end_time")
    @JsonProperty( "end_time")
    private int endTime;
    @JSONField(name = "voice_text_str")
    @JsonProperty( "voice_text_str")
    private String voiceTextStr;
    private int word_size;
    @JSONField(name = "word_list")
    @JsonProperty( "word_list")
    private List<WordListItem> wordList;

}