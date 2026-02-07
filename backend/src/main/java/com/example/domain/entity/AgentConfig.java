package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * AgentConfig - configuration per agent.
 */
@Entity
@Table(name = "agent_config")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "agent_type", length = 30)
    private String agentType;

    @Column(name = "active")
    private boolean active;

    @Column(name = "sensitivity", length = 20)
    private String sensitivity;

    @Column(name = "update_frequency_minutes")
    private Integer updateFrequencyMinutes;

    @Lob
    @Column(name = "focus_areas_json")
    private String focusAreasJson;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
