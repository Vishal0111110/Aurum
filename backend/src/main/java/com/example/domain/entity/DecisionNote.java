package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * DecisionNote - append-only notes for a decision entry.
 */
@Entity
@Table(name = "decision_note")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DecisionNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decision_entry_id", nullable = false)
    private DecisionEntry decisionEntry;

    @Lob
    @Column(name = "note", nullable = false)
    private String note;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
