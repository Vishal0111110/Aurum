package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * DataSourceConfig - configuration for data sources.
 */
@Entity
@Table(name = "data_source_config")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DataSourceConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", length = 100)
    private String name;

    @Column(name = "api_key_status", length = 50)
    private String apiKeyStatus;

    @Column(name = "priority")
    private Integer priority;

    @Lob
    @Column(name = "use_for_json")
    private String useForJson;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
