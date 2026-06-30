package com.timeslot.dto.response;

import com.timeslot.domain.enums.SlotStatus;

import java.time.Instant;
import java.util.UUID;

public record TimeSlotResponse(
    UUID id,
    UUID calendarId,
    Instant startTime,
    Instant endTime,
    SlotStatus status,
    MeetingResponse meeting,
    Instant createdAt,
    Instant updatedAt
) {}
