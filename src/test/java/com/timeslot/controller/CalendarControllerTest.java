package com.timeslot.controller;

import com.timeslot.dto.response.CalendarResponse;
import com.timeslot.exception.GlobalExceptionHandler;
import com.timeslot.exception.ResourceNotFoundException;
import com.timeslot.service.CalendarService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CalendarController.class)
@Import(GlobalExceptionHandler.class)
class CalendarControllerTest {

    @Autowired MockMvc mockMvc;
    @MockBean  CalendarService calendarService;

    private static final UUID CALENDAR_ID = UUID.randomUUID();
    private static final UUID OWNER_ID    = UUID.randomUUID();

    private CalendarResponse sampleCalendar() {
        return new CalendarResponse(CALENDAR_ID, "Syam's Calendar",
            "Personal calendar", OWNER_ID, "syam@example.com", Instant.now());
    }

    @Test
    @DisplayName("GET /calendars/{id} → 200 with calendar details")
    void getCalendar_returns200() throws Exception {
        when(calendarService.getCalendar(CALENDAR_ID)).thenReturn(sampleCalendar());

        mockMvc.perform(get("/api/v1/calendars/{id}", CALENDAR_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(CALENDAR_ID.toString()))
            .andExpect(jsonPath("$.name").value("Syam's Calendar"))
            .andExpect(jsonPath("$.ownerEmail").value("syam@example.com"));
    }

    @Test
    @DisplayName("GET /calendars/{id} → 404 when calendar does not exist")
    void getCalendar_notFound_returns404() throws Exception {
        when(calendarService.getCalendar(CALENDAR_ID))
            .thenThrow(new ResourceNotFoundException("Calendar", CALENDAR_ID));

        mockMvc.perform(get("/api/v1/calendars/{id}", CALENDAR_ID))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Calendar not found with id: " + CALENDAR_ID));
    }

    @Test
    @DisplayName("GET /calendars/user/{userId} → 200 with calendar for user")
    void getCalendarByUser_returns200() throws Exception {
        when(calendarService.getCalendarByUser(OWNER_ID)).thenReturn(sampleCalendar());

        mockMvc.perform(get("/api/v1/calendars/user/{userId}", OWNER_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ownerId").value(OWNER_ID.toString()))
            .andExpect(jsonPath("$.name").value("Syam's Calendar"));
    }

    @Test
    @DisplayName("GET /calendars/user/{userId} → 404 when user has no calendar")
    void getCalendarByUser_notFound_returns404() throws Exception {
        when(calendarService.getCalendarByUser(OWNER_ID))
            .thenThrow(new ResourceNotFoundException("Calendar for user", OWNER_ID));

        mockMvc.perform(get("/api/v1/calendars/user/{userId}", OWNER_ID))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Calendar for user not found with id: " + OWNER_ID));
    }
}
