package fun.myia.pal.server.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Date;

/**
 * 绘本实体类
 * 支持直接作为网络传输对象，包含完整的Bean Validation注解
 * 使用JPA生命周期注解自动处理默认值
 */
@Entity
@Table(name = "storybook")
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Storybook extends BaseEntity {

    /**
     * 绘本名称
     */
    @Column(name = "name", nullable = false, length = 255)
    @NotBlank(message = "绘本名称不能为空")
    @Size(max = 255, message = "绘本名称不能超过255个字符")
    private String name;

    /**
     * 原始文件名
     */
    @Column(name = "original_filename", length = 255)
    @Size(max = 255, message = "原始文件名不能超过255个字符")
    private String originalFilename;

    /**
     * OSS存储URL
     */
    @Column(name = "oss_url", nullable = false, length = 500)
    @NotBlank(message = "文件URL不能为空")
    @Size(max = 500, message = "文件URL不能超过500个字符")
    private String ossUrl;

    /**
     * 文件大小（字节）
     */
    @Column(name = "file_size")
    @Min(value = 0, message = "文件大小不能为负数")
    @Max(value = 20971520, message = "文件大小不能超过20MB")
    private Long fileSize;

    /**
     * 文件类型
     */
    @Column(name = "file_type", length = 50)
    @Size(max = 50, message = "文件类型不能超过50个字符")
    private String fileType;

    /**
     * 上传时间
     */
    @Column(name = "upload_date", nullable = false)
    private Date uploadTime;

    /**
     * 上传用户的微信昵称
     */
    @Column(name = "wx_nickname", length = 100)
    @Size(max = 100, message = "微信昵称不能超过100个字符")
    private String wxNickname;

    /**
     * 上传用户的微信ID
     */
    @Column(name = "wx_id", nullable = false, length = 100)
    @NotBlank(message = "微信ID不能为空")
    @Size(max = 100, message = "微信ID不能超过100个字符")
    private String wxId;

    /**
     * 关联的孩子ID
     */
    @Column(name = "child_id")
    @Min(value = 1, message = "孩子ID必须为正数")
    private Long childId;

    /**
     * 绘本状态（0: 正常, 1: 已删除）
     */
    @Column(name = "status", nullable = false)
    @Min(value = 0, message = "状态值不能为负数")
    @Max(value = 1, message = "状态值只能为0或1")
    private Integer status = 0;

    /**
     * 是否已通过大模型识别标题
     */
    @Column(name = "title_recognized", nullable = false)
    @NotNull(message = "标题识别状态不能为空")
    private Boolean titleRecognized = false;

    /**
     * 大模型识别的标题
     */
    @Column(name = "recognized_title", length = 255)
    @Size(max = 255, message = "识别标题不能超过255个字符")
    private String recognizedTitle;

    /**
     * 绘本描述
     */
    @Column(name = "description", length = 1000)
    @Size(max = 1000, message = "绘本描述不能超过1000个字符")
    private String description;

    /**
     * 标签（JSON格式存储）
     */
    @Column(name = "tags", length = 500)
    @Size(max = 500, message = "标签不能超过500个字符")
    private String tags;

    /**
     * 是否为图片文件（true: 图片, false: PDF等其他文件）
     */
    @Column(name = "is_image", nullable = false)
    @NotNull(message = "文件类型标识不能为空")
    private Boolean isImage = true;

    /**
     * 绘本文字部分的完整内容（由AI识别）
     */
    @Column(name = "story", columnDefinition = "TEXT")
    private String story;

    /**
     * 可以跟用户交流的3个问题（由AI生成）
     */
    @Column(name = "questions", columnDefinition = "TEXT")
    private String questions;

    /**
     * 绘本封面URL(PDF第一页图片)
     */
    @Column(name = "cover_url", length = 500)
    @Size(max = 500, message = "封面URL不能超过500个字符")
    private String coverUrl;

    /**
     * 是否已生成封面(0:未生成，1:已生成)
     */
    @Column(name = "cover_generated", nullable = false)
    @NotNull(message = "封面生成状态不能为空")
    private Boolean coverGenerated = false;

    /**
     * JPA生命周期回调：在持久化之前设置默认值
     * 这样可以避免在Service层手动设置这些值
     */
    @PrePersist
    protected void onCreate() {
        if (this.uploadTime == null) {
            this.uploadTime = new Date();
        }
        if (this.status == null) {
            this.status = 0;
        }
        if (this.titleRecognized == null) {
            this.titleRecognized = false;
        }
        if (this.isImage == null) {
            this.isImage = true;
        }
        if (this.coverGenerated == null) {
            this.coverGenerated = false;
        }
    }
} 