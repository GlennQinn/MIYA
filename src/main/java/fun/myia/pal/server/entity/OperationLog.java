package fun.myia.pal.server.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
@Table(name = "operation_log")
public class OperationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected Long id;

    private String operateType;
    private Long childId;
    private String beforeValue;
    private String afterValue;

    @CreationTimestamp
    @Column(name = "create_time", columnDefinition = "DATETIME(6)", updatable = false)
    private LocalDateTime createTime;   // 数据创建时间戳

}
