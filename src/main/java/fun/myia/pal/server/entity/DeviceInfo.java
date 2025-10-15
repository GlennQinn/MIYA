package fun.myia.pal.server.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "device_info")
public class DeviceInfo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "device_id", unique = true)
    private String deviceId;

    @Column(name = "child_id", unique = true)
    private Long childId;  // 与 child_info.id 一对一绑定

    @Column(length = 100)
    private String voice;

    @CreationTimestamp
    @Column(name = "create_time", columnDefinition = "DATETIME(6)", updatable = false)
    private LocalDateTime createTime;

    @UpdateTimestamp
    @Column(name = "update_time", columnDefinition = "DATETIME(6)")
    private LocalDateTime updateTime;

}
