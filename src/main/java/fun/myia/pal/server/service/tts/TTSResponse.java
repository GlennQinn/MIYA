/**
 * Copyright 2025 bejson.com
 */
package fun.myia.pal.server.service.tts;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.ToString;

/**
 * Auto-generated: 2025-05-05 12:57:59
 *
 * @author bejson.com (i@bejson.com)
 * @website http://www.bejson.com/java2pojo/
 */
@Data
@ToString(exclude = {"data"})
public class TTSResponse {

    private String reqid;
    private int code;
    private String operation;
    private String message;
    private int sequence;
    private String data;
    private Addition addition;


}