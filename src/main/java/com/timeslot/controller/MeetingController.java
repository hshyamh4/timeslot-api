package com.timeslot.controller;

import com.timeslot.dto.response.MeetingResponse;
import com.timeslot.dto.response.PageResponse;
import com.timeslot.service.MeetingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/calendars/{calendarId}/meetings")
@RequiredArgsConstructor
@Tag(name = "Meetings", description = "View and manage scheduled meetings")
public class MeetingController {

    private final MeetingService meetingService;

    @GetMapping("/{meetingId}")
    @Operation(summary = "Get a specific meeting")
    public ResponseEntity<MeetingResponse> getMeeting(
        @PathVariable UUID calendarId,
        @PathVariable UUID meetingId
    ) {
        return ResponseEntity.ok(meetingService.getMeeting(calendarId, meetingId));
    }

    @DeleteMapping("/{meetingId}")
    @Operation(summary = "Cancel a meeting (reverts slot to FREE)")
    public ResponseEntity<Void> cancelMeeting(
        @PathVariable UUID calendarId,
        @PathVariable UUID meetingId
    ) {
        meetingService.cancelMeeting(calendarId, meetingId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "List meetings in a calendar within a time range")
    public ResponseEntity<PageResponse<MeetingResponse>> listMeetings(
        @PathVariable UUID calendarId,
        @RequestParam(required = false) Instant from,
        @RequestParam(required = false) Instant to,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        Instant resolvedFrom = from != null ? from : Instant.now().truncatedTo(ChronoUnit.DAYS);
        Instant resolvedTo   = to   != null ? to   : resolvedFrom.plus(30, ChronoUnit.DAYS);
        // Sort is handled inside JPQL: ORDER BY ts.startTime ASC
        var pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(meetingService.listMeetings(calendarId, resolvedFrom, resolvedTo, pageable));
    }
}
