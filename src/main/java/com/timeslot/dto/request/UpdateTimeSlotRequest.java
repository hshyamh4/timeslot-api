package com.timeslot.dto.request;

import com.timeslot.domain.enums.SlotStatus;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record UpdateTimeSlotRequest(
    Instant startTime,
    Instant endTime,
    @NotNull SlotStatus status
) {}
