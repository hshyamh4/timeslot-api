package com.timeslot.dto.response;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
    UUID id,
    String email,
    String name,
    UUID calendarId,
    Instant createdAt
) {}
