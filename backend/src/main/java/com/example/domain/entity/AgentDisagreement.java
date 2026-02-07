package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * AgentDisagreement - tracks when user decisions differ from agents.
 */
@Entity
@Table(name = "agent_disagreement")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentDisagreement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "agent", length = 50)
    private String agent;

    @Column(name = "decision", length = 200)
    private String decision;

    @Column(name = "outcome", length = 50)
    private String outcome;

    @CreationTimestamp
    @Column(name = "recorded_at", updatable = false)
    private LocalDateTime recordedAt;
}
