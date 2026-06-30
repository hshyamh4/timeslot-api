package com.timeslot.repository;

import com.timeslot.domain.model.Calendar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface CalendarRepository extends JpaRepository<Calendar, UUID> {

    @Query("SELECT c FROM Calendar c WHERE c.owner.id = :userId")
    Optional<Calendar> findByOwnerId(UUID userId);

    @Query("SELECT c FROM Calendar c JOIN FETCH c.owner WHERE c.id = :id")
    Optional<Calendar> findByIdWithOwner(UUID id);
}
