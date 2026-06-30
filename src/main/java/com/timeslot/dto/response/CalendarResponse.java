package com.timeslot.dto.response;

import java.time.Instant;
import java.util.UUID;

public record CalendarResponse(
    UUID id,
    String name,
    String description,
    UUID ownerId,
    String ownerEmail,
    Instant createdAt
) {}
