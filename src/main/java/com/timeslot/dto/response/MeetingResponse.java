package com.timeslot.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MeetingResponse(
    UUID id,
    String title,
    String description,
    UUID timeSlotId,
    Instant startTime,
    Instant endTime,
    List<String> participants,
    Instant createdAt
) {}
