package com.timeslot.repository;

import com.timeslot.domain.model.Meeting;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeetingRepository extends JpaRepository<Meeting, UUID> {

    @Query("""
        SELECT m FROM Meeting m
        JOIN FETCH m.timeSlot ts
        WHERE ts.calendar.id = :calendarId
        AND ts.startTime >= :from
        AND ts.endTime <= :to
        ORDER BY ts.startTime ASC
        """)
    Page<Meeting> findByCalendarAndTimeRange(
        @Param("calendarId") UUID calendarId,
        @Param("from") Instant from,
        @Param("to") Instant to,
        Pageable pageable
    );

    @Query("""
        SELECT m FROM Meeting m
        JOIN FETCH m.timeSlot ts
        WHERE ts.id = :slotId
        """)
    Optional<Meeting> findByTimeSlotId(@Param("slotId") UUID slotId);

    @Query("""
        SELECT m FROM Meeting m
        JOIN FETCH m.timeSlot ts
        JOIN m.participants p
        WHERE p = :email
        AND ts.startTime >= :from
        ORDER BY ts.startTime ASC
        """)
    List<Meeting> findByParticipantEmail(
        @Param("email") String email,
        @Param("from") Instant from
    );
}
