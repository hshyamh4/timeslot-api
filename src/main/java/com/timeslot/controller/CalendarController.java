package com.timeslot.controller;

import com.timeslot.dto.response.CalendarResponse;
import com.timeslot.service.CalendarService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/calendars")
@RequiredArgsConstructor
@Tag(name = "Calendars", description = "Calendar operations")
public class CalendarController {

    private final CalendarService calendarService;

    @GetMapping("/{calendarId}")
    @Operation(summary = "Get calendar details")
    public ResponseEntity<CalendarResponse> getCalendar(@PathVariable UUID calendarId) {
        return ResponseEntity.ok(calendarService.getCalendar(calendarId));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get calendar by user ID")
    public ResponseEntity<CalendarResponse> getCalendarByUser(@PathVariable UUID userId) {
        return ResponseEntity.ok(calendarService.getCalendarByUser(userId));
    }
}
