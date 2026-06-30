package com.timeslot.controller;

import com.timeslot.dto.response.MeetingResponse;
import com.timeslot.dto.response.PageResponse;
import com.timeslot.exception.GlobalExceptionHandler;
import com.timeslot.exception.ResourceNotFoundException;
import com.timeslot.service.MeetingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MeetingController.class)
@Import(GlobalExceptionHandler.class)
class MeetingControllerTest {

    @Autowired MockMvc mockMvc;
    @MockBean  MeetingService meetingService;

    private static final UUID CALENDAR_ID = UUID.randomUUID();
    private static final UUID MEETING_ID  = UUID.randomUUID();
    private static final UUID SLOT_ID     = UUID.randomUUID();

    private final Instant start = Instant.now().plus(1, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
    private final Instant end   = Instant.now().plus(2, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);

    private MeetingResponse sampleMeeting() {
        return new MeetingResponse(MEETING_ID, "Team Sync", "Weekly sync",
            SLOT_ID, start, end, List.of("sarith@example.com"), Instant.now());
    }

    // ── Get ───────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /meetings/{meetingId} → 200 with meeting details")
    void getMeeting_returns200() throws Exception {
        when(meetingService.getMeeting(CALENDAR_ID, MEETING_ID)).thenReturn(sampleMeeting());

        mockMvc.perform(get("/api/v1/calendars/{calendarId}/meetings/{meetingId}",
                        CALENDAR_ID, MEETING_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(MEETING_ID.toString()))
            .andExpect(jsonPath("$.title").value("Team Sync"))
            .andExpect(jsonPath("$.participants[0]").value("sarith@example.com"));
    }

    @Test
    @DisplayName("GET /meetings/{meetingId} → 404 when meeting does not exist")
    void getMeeting_notFound_returns404() throws Exception {
        when(meetingService.getMeeting(CALENDAR_ID, MEETING_ID))
            .thenThrow(new ResourceNotFoundException("Meeting", MEETING_ID));

        mockMvc.perform(get("/api/v1/calendars/{calendarId}/meetings/{meetingId}",
                        CALENDAR_ID, MEETING_ID))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Meeting not found with id: " + MEETING_ID));
    }

    // ── Cancel ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("DELETE /meetings/{meetingId} → 204 when meeting is cancelled")
    void cancelMeeting_returns204() throws Exception {
        doNothing().when(meetingService).cancelMeeting(CALENDAR_ID, MEETING_ID);

        mockMvc.perform(delete("/api/v1/calendars/{calendarId}/meetings/{meetingId}",
                        CALENDAR_ID, MEETING_ID))
            .andExpect(status().isNoContent());

        verify(meetingService).cancelMeeting(CALENDAR_ID, MEETING_ID);
    }

    @Test
    @DisplayName("DELETE /meetings/{meetingId} → 404 when meeting does not exist")
    void cancelMeeting_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Meeting", MEETING_ID))
            .when(meetingService).cancelMeeting(CALENDAR_ID, MEETING_ID);

        mockMvc.perform(delete("/api/v1/calendars/{calendarId}/meetings/{meetingId}",
                        CALENDAR_ID, MEETING_ID))
            .andExpect(status().isNotFound());
    }

    // ── List ──────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /meetings → 200 with paginated meeting list")
    void listMeetings_returns200() throws Exception {
        var pageResponse = PageResponse.from(new PageImpl<>(List.of(sampleMeeting())));
        when(meetingService.listMeetings(eq(CALENDAR_ID), any(), any(), any()))
            .thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/calendars/{calendarId}/meetings", CALENDAR_ID)
                .param("from", start.toString())
                .param("to", end.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.content[0].title").value("Team Sync"))
            .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("GET /meetings → 200 with default time range when from/to omitted")
    void listMeetings_defaultRange_returns200() throws Exception {
        var pageResponse = PageResponse.from(new PageImpl<MeetingResponse>(List.of()));
        when(meetingService.listMeetings(eq(CALENDAR_ID), any(), any(), any()))
            .thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/calendars/{calendarId}/meetings", CALENDAR_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.totalElements").value(0));
    }
}
