package fun.myia.pal.server.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * @author iforgetyou on 2018/9/17.
 * Desc:
 */
@MappedSuperclass
@Data
public abstract class BaseEntity implements Serializable {

    /**
     * 唯一标示：id
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected Long id;
    /**
     * 创建时间
     */
    protected Date createTime;
    /**
     * 更新时间
     */
    protected Date updateTime;


    @PrePersist
    public void init() {
        this.createTime = new Date();
        this.updateTime = new Date();
    }

    @PreUpdate
    public void update() {
        this.updateTime = new Date();
    }
}
