package com.timeslot.controller;

import com.timeslot.domain.enums.SlotStatus;
import com.timeslot.dto.request.BookMeetingRequest;
import com.timeslot.dto.request.CreateTimeSlotRequest;
import com.timeslot.dto.request.UpdateTimeSlotRequest;
import com.timeslot.dto.response.*;
import com.timeslot.service.MeetingService;
import com.timeslot.service.TimeSlotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/calendars/{calendarId}/slots")
@RequiredArgsConstructor
@Tag(name = "Time Slots", description = "Manage available time slots in a calendar")
public class TimeSlotController {

    private final TimeSlotService timeSlotService;
    private final MeetingService meetingService;

    @PostMapping
    @Operation(summary = "Create a new available time slot")
    public ResponseEntity<TimeSlotResponse> createSlot(
        @PathVariable UUID calendarId,
        @Valid @RequestBody CreateTimeSlotRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(timeSlotService.createSlot(calendarId, request));
    }

    @GetMapping("/{slotId}")
    @Operation(summary = "Get a specific time slot")
    public ResponseEntity<TimeSlotResponse> getSlot(
        @PathVariable UUID calendarId,
        @PathVariable UUID slotId
    ) {
        return ResponseEntity.ok(timeSlotService.getSlot(calendarId, slotId));
    }

    @PutMapping("/{slotId}")
    @Operation(summary = "Update a time slot (time and/or status)")
    public ResponseEntity<TimeSlotResponse> updateSlot(
        @PathVariable UUID calendarId,
        @PathVariable UUID slotId,
        @Valid @RequestBody UpdateTimeSlotRequest request
    ) {
        return ResponseEntity.ok(timeSlotService.updateSlot(calendarId, slotId, request));
    }

    @DeleteMapping("/{slotId}")
    @Operation(summary = "Delete a time slot (must be FREE or BUSY)")
    public ResponseEntity<Void> deleteSlot(
        @PathVariable UUID calendarId,
        @PathVariable UUID slotId
    ) {
        timeSlotService.deleteSlot(calendarId, slotId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "List time slots with optional status and time range filter")
    public ResponseEntity<PageResponse<TimeSlotResponse>> listSlots(
        @PathVariable UUID calendarId,
        @Parameter(description = "Filter by status: FREE, BUSY, BOOKED")
        @RequestParam(required = false) SlotStatus status,
        @Parameter(description = "Range start (ISO-8601, e.g. 2026-07-01T00:00:00Z)")
        @RequestParam(required = false) Instant from,
        @Parameter(description = "Range end (ISO-8601)")
        @RequestParam(required = false) Instant to,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        var pageable = PageRequest.of(page, size, Sort.by("startTime").ascending());
        return ResponseEntity.ok(timeSlotService.listSlots(calendarId, status, from, to, pageable));
    }

    @GetMapping("/availability")
    @Operation(summary = "Get aggregated availability summary for a time range")
    public ResponseEntity<AvailabilityResponse> getAvailability(
        @PathVariable UUID calendarId,
        @RequestParam Instant from,
        @RequestParam Instant to
    ) {
        return ResponseEntity.ok(timeSlotService.getAvailability(calendarId, from, to));
    }

    @PostMapping("/{slotId}/book")
    @Operation(summary = "Book a meeting on a FREE slot")
    public ResponseEntity<MeetingResponse> bookMeeting(
        @PathVariable UUID calendarId,
        @PathVariable UUID slotId,
        @Valid @RequestBody BookMeetingRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(meetingService.bookMeeting(calendarId, slotId, request));
    }
}
