package fun.myia.pal.server.entity.dify;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.UUID;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
@Table(name = "end_users")
public class EndUsers {

    @Id
    @Column(columnDefinition = "uuid")
    protected UUID id;

    private String type;
    @Column(name = "app_id",columnDefinition = "uuid")
    private UUID appId;
    private String sessionId;

    private Date createdAt;
    private Date updatedAt;

}
