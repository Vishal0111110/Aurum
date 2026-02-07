package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * DecisionReplayScenario - counterfactual replay scenario.
 */
@Entity
@Table(name = "decision_replay_scenario")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DecisionReplayScenario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decision_entry_id", nullable = false)
    private DecisionEntry decisionEntry;

    @Column(name = "scenario_name", length = 100)
    private String scenarioName;

    @Lob
    @Column(name = "outcome_json")
    private String outcomeJson;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
