package com.timeslot.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AvailabilityResponse(
    UUID calendarId,
    Instant from,
    Instant to,
    long totalSlots,
    long freeSlots,
    long busySlots,
    long bookedSlots,
    List<TimeSlotResponse> slots
) {}
