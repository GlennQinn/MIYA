package fun.myia.pal.server.entity;


import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 微信用户信息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_info", indexes = {
        @Index(name = "idx_wechat_id", columnList = "wechat_id", unique = true)
})
public class WxUserInfo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;    // 索引ID

    @Column(name = "wechat_id", length = 64, unique = true)
    private String wechatId;    // 微信账号

    @Column(name = "openid", length = 64, unique = true)
    private String openid;      // 微信openid

    @Column(name = "username", length = 64)
    private String username;    // 微信用户名

    @Column(name = "nick_name", length = 64)
    private String nickName;    // 微信昵称

    @Column(name = "photo_url", length = 255)
    private String photoUrl;    // 头像图片链接

    @Column(name = "avatar_url", length = 255)
    private String avatarUrl;   // 微信头像URL

    @Column(name = "gender")
    private Integer gender;     // 性别 0-未知，1-男性，2-女性

    @Column(name = "country", length = 64)
    private String country;     // 国家

    @Column(name = "province", length = 64)
    private String province;    // 省份

    @Column(name = "city", length = 64)
    private String city;        // 城市

    @Column(name = "language", length = 32)
    private String language;    // 语言

    @CreationTimestamp
    @Column(name = "create_time", columnDefinition = "DATETIME(6)", updatable = false)
    private LocalDateTime createTime;   // 数据创建时间戳

    @UpdateTimestamp
    @Column(name = "update_time", columnDefinition = "DATETIME(6)")
    private LocalDateTime updateTime;   // 数据更新时间戳

}
