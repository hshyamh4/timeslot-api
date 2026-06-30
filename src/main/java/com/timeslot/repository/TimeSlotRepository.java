package com.timeslot.repository;

import com.timeslot.domain.enums.SlotStatus;
import com.timeslot.domain.model.TimeSlot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, UUID> {

    @Query("""
        SELECT ts FROM TimeSlot ts
        WHERE ts.calendar.id = :calendarId
        AND ts.startTime >= :from
        AND ts.endTime <= :to
        ORDER BY ts.startTime ASC
        """)
    Page<TimeSlot> findByCalendarAndTimeRange(
        @Param("calendarId") UUID calendarId,
        @Param("from") Instant from,
        @Param("to") Instant to,
        Pageable pageable
    );

    @Query("""
        SELECT ts FROM TimeSlot ts
        WHERE ts.calendar.id = :calendarId
        AND ts.status = :status
        AND ts.startTime >= :from
        AND ts.endTime <= :to
        ORDER BY ts.startTime ASC
        """)
    Page<TimeSlot> findByCalendarAndStatusAndTimeRange(
        @Param("calendarId") UUID calendarId,
        @Param("status") SlotStatus status,
        @Param("from") Instant from,
        @Param("to") Instant to,
        Pageable pageable
    );

    /**
     * Overlap check: slot overlaps if it starts before new end AND ends after new start.
     * Excludes FREE slots (they can overlap) — only BUSY/BOOKED block.
     * excludeId used on update to ignore the slot being edited.
     */
    @Query("""
        SELECT COUNT(ts) > 0 FROM TimeSlot ts
        WHERE ts.calendar.id = :calendarId
        AND ts.status <> com.timeslot.domain.enums.SlotStatus.FREE
        AND ts.startTime < :endTime
        AND ts.endTime > :startTime
        AND (:excludeId IS NULL OR ts.id <> :excludeId)
        """)
    boolean existsOverlappingBusySlot(
        @Param("calendarId") UUID calendarId,
        @Param("startTime") Instant startTime,
        @Param("endTime") Instant endTime,
        @Param("excludeId") UUID excludeId
    );

    @Query("""
        SELECT ts FROM TimeSlot ts
        LEFT JOIN FETCH ts.meeting
        WHERE ts.id = :id
        """)
    Optional<TimeSlot> findByIdWithMeeting(@Param("id") UUID id);

    @Query("""
        SELECT ts FROM TimeSlot ts
        WHERE ts.calendar.id = :calendarId
        ORDER BY ts.startTime ASC
        """)
    Page<TimeSlot> findByCalendarId(@Param("calendarId") UUID calendarId, Pageable pageable);
}
