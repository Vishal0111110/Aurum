package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * UserPreference - user preferences and notification settings.
 */
@Entity
@Table(name = "user_preference")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "theme", length = 20)
    private String theme;

    @Column(name = "chart_type", length = 30)
    private String chartType;

    @Column(name = "number_format", length = 30)
    private String numberFormat;

    @Lob
    @Column(name = "notifications_json")
    private String notificationsJson;

    @Column(name = "time_zone", length = 60)
    private String timeZone;

    @Column(name = "market_hours_mode", length = 20)
    private String marketHoursMode;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
