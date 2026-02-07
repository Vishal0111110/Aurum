package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * SystemConfig - system-level configuration.
 */
@Entity
@Table(name = "system_config")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "default_mode", length = 20)
    private String defaultMode;

    @Column(name = "auto_switch_to_live")
    private boolean autoSwitchToLive;

    @Column(name = "data_retention_years")
    private Integer dataRetentionYears;

    @Column(name = "research_archive_months")
    private Integer researchArchiveMonths;

    @Column(name = "calc_version", length = 50)
    private String calculationVersion;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
