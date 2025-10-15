package fun.myia.pal.server.entity;


import com.alibaba.fastjson.JSON;
import com.aliyuncs.utils.StringUtils;
import fun.myia.pal.server.constant.DefaultValues;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 微信关联的孩子用户信息
 */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@Table(name = "child_info")
public class ChildInfo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "parent_id")
    private Long parentId;
    // 关联的家长weixin ID
    @Column(name = "wechat_id", length = 64, unique = true)
    private String wechatId;    // 微信账号

    @Column(name = "child_name")
    private String childName;

    private Integer age;

    private Integer gender; // 0 = 女, 1 = 男

    @Column(name = "english_level")
    private String englishLevel;

    /**
     * 手动设置的英语评级结果
     * 如果存在，则优先使用此评级结果
     * 如果为null，则使用自动评估的结果（englishLevel字段）
     */
    @Column(name = "manual_english_level", columnDefinition = "TEXT")
    private String manualEnglishLevel;

    private LocalDate birthday;

    private String description;

    private String locale;

    @Column(name = "avatar_url", columnDefinition = "TEXT")
    private String avatarUrl;

    @Column(name = "speaking_speed", columnDefinition = "JSON")
    private String speakingSpeed;

    @Column(columnDefinition = "JSON")
    private String tags;

    @Column(columnDefinition = "JSON")
    private String report;

    /**
     * 性格标签，多个标签用逗号分隔
     * 例如：开朗,善良,勇敢,细心,好奇,乐观,耐心,自信,幽默,独立
     */
    @Column(name = "personality_traits", columnDefinition = "TEXT")
    private String personalityTraits;

    /**
     * 兴趣爱好，多个爱好用逗号分隔
     * 例如：绘画,音乐,舞蹈,科学,运动,阅读,手工,游戏,旅行
     */
    @Column(name = "hobbies", columnDefinition = "TEXT")
    private String hobbies;

    /**
     * 孩子的档案信息，由AI生成的综合评估
     */
    @Column(name = "archive", columnDefinition = "TEXT")
    private String archive;

    /**
     * 陪伴时长，单位：秒
     */
    @Column(name = "accompany_time")
    private Long accompanyTime;

    /**
     * 聊天记录删除时间
     * 用于一键删除功能，记录用户点击删除的时间点
     * 只返回此时间点之后的聊天记录
     */
    @Column(name = "chat_delete_time", columnDefinition = "DATETIME(6)")
    private LocalDateTime chatDeleteTime;

    @CreationTimestamp
    @Column(name = "create_time", columnDefinition = "DATETIME(6)", updatable = false)
    private LocalDateTime createTime;

    @UpdateTimestamp
    @Column(name = "update_time", columnDefinition = "DATETIME(6)")
    private LocalDateTime updateTime;

    /**
     * JPA实体持久化前的回调方法
     * 在孩子信息首次保存到数据库前执行初始化逻辑
     */
    @PrePersist
    public void prePersist() {
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();

        // 设置默认 speakingSpeed
        if (this.speakingSpeed == null) {
            SpeakingInfo defaultInfo = new SpeakingInfo();
            this.speakingSpeed = JSON.toJSONString(defaultInfo);
        }
        // 设置默认英语评级
        // 当孩子信息首次存入数据库时，设置初始的英语评级为1级
        if (StringUtils.isEmpty(this.englishLevel)) {
            this.englishLevel = DefaultValues.DEFAULT_ENGLISH_LEVEL;
        }
    }
}
