/**
  * Copyright 2025 bejson.com 
  */
package fun.myia.pal.server.entity;

import com.alibaba.fastjson.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * Auto-generated: 2025-05-18 8:8:23
 *
 * @author bejson.com (i@bejson.com)
 * @website http://www.bejson.com/java2pojo/
 */
@Data
public class WordListItem {

    private String word;
    @JSONField(name = "start_time")
    @JsonProperty( "start_time")
    private int startTime;
    @JSONField(name = "end_time")
    @JsonProperty( "end_time")
    private int endTime;
}