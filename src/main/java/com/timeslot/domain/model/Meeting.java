package com.timeslot.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "meetings", indexes = {
    @Index(name = "idx_meetings_slot", columnList = "time_slot_id")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Meeting {

    @Id
    @UuidGenerator
    @Column(columnDefinition = "CHAR(36)", updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 1000)
    private String description;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "time_slot_id", nullable = false, unique = true)
    private TimeSlot timeSlot;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
        name = "meeting_participants",
        joinColumns = @JoinColumn(name = "meeting_id"),
        indexes = @Index(name = "idx_mp_meeting_id", columnList = "meeting_id")
    )
    @Column(name = "participant_email", length = 100)
    @Builder.Default
    private List<String> participants = new ArrayList<>();

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;
}
