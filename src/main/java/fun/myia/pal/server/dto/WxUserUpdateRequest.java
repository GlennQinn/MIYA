package fun.myia.pal.server.dto;

import lombok.Data;

@Data
public class WxUserUpdateRequest {
    private String openid;      // 微信openid
    private String nickName;    // 微信昵称
    private String avatarUrl;   // 微信头像URL
    private Integer gender;     // 性别 0-未知，1-男性，2-女性
    private String country;     // 国家
    private String province;    // 省份
    private String city;        // 城市
    private String language;    // 语言
} 