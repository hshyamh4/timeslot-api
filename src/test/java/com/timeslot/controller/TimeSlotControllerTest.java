package com.timeslot.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.timeslot.domain.enums.SlotStatus;
import com.timeslot.dto.response.AvailabilityResponse;
import com.timeslot.dto.response.MeetingResponse;
import com.timeslot.dto.response.PageResponse;
import com.timeslot.dto.response.TimeSlotResponse;
import com.timeslot.exception.BusinessException;
import com.timeslot.exception.GlobalExceptionHandler;
import com.timeslot.exception.ResourceNotFoundException;
import com.timeslot.service.MeetingService;
import com.timeslot.service.TimeSlotService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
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

@WebMvcTest(TimeSlotController.class)
@Import(GlobalExceptionHandler.class)
class TimeSlotControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean  TimeSlotService timeSlotService;
    @MockBean  MeetingService  meetingService;

    private static final UUID CALENDAR_ID = UUID.randomUUID();
    private static final UUID SLOT_ID     = UUID.randomUUID();
    private static final UUID MEETING_ID  = UUID.randomUUID();

    private final Instant start = Instant.now().plus(1, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
    private final Instant end   = Instant.now().plus(2, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);

    private TimeSlotResponse freeSlot() {
        return new TimeSlotResponse(SLOT_ID, CALENDAR_ID, start, end,
            SlotStatus.FREE, null, Instant.now(), Instant.now());
    }

    private TimeSlotResponse bookedSlot() {
        var meeting = new MeetingResponse(MEETING_ID, "Team Sync", null,
            SLOT_ID, start, end, List.of("sarith@example.com"), Instant.now());
        return new TimeSlotResponse(SLOT_ID, CALENDAR_ID, start, end,
            SlotStatus.BOOKED, meeting, Instant.now(), Instant.now());
    }

    // ── Create ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("POST /slots → 201 when slot is created successfully")
    void createSlot_returns201() throws Exception {
        when(timeSlotService.createSlot(eq(CALENDAR_ID), any())).thenReturn(freeSlot());

        mockMvc.perform(post("/api/v1/calendars/{calendarId}/slots", CALENDAR_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"startTime":"%s","endTime":"%s"}
                        """.formatted(start, end)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(SLOT_ID.toString()))
            .andExpect(jsonPath("$.status").value("FREE"));
    }

    @Test
    @DisplayName("POST /slots → 400 when startTime is missing")
    void createSlot_missingStartTime_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/calendars/{calendarId}/slots", CALENDAR_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"endTime":"%s"}
                        """.formatted(end)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.startTime").exists());
    }

    @Test
    @DisplayName("POST /slots → 409 when slot overlaps an existing slot")
    void createSlot_overlap_returns409() throws Exception {
        when(timeSlotService.createSlot(eq(CALENDAR_ID), any()))
            .thenThrow(new BusinessException("Time slot overlaps with an existing busy or booked slot"));

        mockMvc.perform(post("/api/v1/calendars/{calendarId}/slots", CALENDAR_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"startTime":"%s","endTime":"%s"}
                        """.formatted(start, end)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Time slot overlaps with an existing busy or booked slot"));
    }

    // ── Get ───────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /slots/{slotId} → 200 with slot details")
    void getSlot_returns200() throws Exception {
        when(timeSlotService.getSlot(CALENDAR_ID, SLOT_ID)).thenReturn(freeSlot());

        mockMvc.perform(get("/api/v1/calendars/{calendarId}/slots/{slotId}", CALENDAR_ID, SLOT_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(SLOT_ID.toString()))
            .andExpect(jsonPath("$.calendarId").value(CALENDAR_ID.toString()))
            .andExpect(jsonPath("$.status").value("FREE"));
    }

    @Test
    @DisplayName("GET /slots/{slotId} → 404 when slot does not exist")
    void getSlot_notFound_returns404() throws Exception {
        when(timeSlotService.getSlot(CALENDAR_ID, SLOT_ID))
            .thenThrow(new ResourceNotFoundException("TimeSlot", SLOT_ID));

        mockMvc.perform(get("/api/v1/calendars/{calendarId}/slots/{slotId}", CALENDAR_ID, SLOT_ID))
            .andExpect(status().isNotFound());
    }

    // ── Update ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("PUT /slots/{slotId} → 200 when slot is updated")
    void updateSlot_returns200() throws Exception {
        var updated = new TimeSlotResponse(SLOT_ID, CALENDAR_ID, start, end,
            SlotStatus.BUSY, null, Instant.now(), Instant.now());
        when(timeSlotService.updateSlot(eq(CALENDAR_ID), eq(SLOT_ID), any())).thenReturn(updated);

        mockMvc.perform(put("/api/v1/calendars/{calendarId}/slots/{slotId}", CALENDAR_ID, SLOT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"status":"BUSY"}
                        """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("BUSY"));
    }

    @Test
    @DisplayName("PUT /slots/{slotId} → 409 when slot is already BOOKED")
    void updateSlot_booked_returns409() throws Exception {
        when(timeSlotService.updateSlot(eq(CALENDAR_ID), eq(SLOT_ID), any()))
            .thenThrow(new BusinessException("Cannot modify a booked slot. Cancel the meeting first."));

        mockMvc.perform(put("/api/v1/calendars/{calendarId}/slots/{slotId}", CALENDAR_ID, SLOT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"status":"BUSY"}
                        """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Cannot modify a booked slot. Cancel the meeting first."));
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("DELETE /slots/{slotId} → 204 when slot is deleted")
    void deleteSlot_returns204() throws Exception {
        doNothing().when(timeSlotService).deleteSlot(CALENDAR_ID, SLOT_ID);

        mockMvc.perform(delete("/api/v1/calendars/{calendarId}/slots/{slotId}", CALENDAR_ID, SLOT_ID))
            .andExpect(status().isNoContent());

        verify(timeSlotService).deleteSlot(CALENDAR_ID, SLOT_ID);
    }

    @Test
    @DisplayName("DELETE /slots/{slotId} → 409 when slot is BOOKED")
    void deleteSlot_booked_returns409() throws Exception {
        doThrow(new BusinessException("Cannot delete a booked slot. Cancel the meeting first."))
            .when(timeSlotService).deleteSlot(CALENDAR_ID, SLOT_ID);

        mockMvc.perform(delete("/api/v1/calendars/{calendarId}/slots/{slotId}", CALENDAR_ID, SLOT_ID))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Cannot delete a booked slot. Cancel the meeting first."));
    }

    // ── List ──────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /slots → 200 with paginated slot list")
    void listSlots_returns200() throws Exception {
        var pageResponse = PageResponse.from(new PageImpl<>(List.of(freeSlot())));
        when(timeSlotService.listSlots(eq(CALENDAR_ID), any(), any(), any(), any()))
            .thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/calendars/{calendarId}/slots", CALENDAR_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.content[0].status").value("FREE"))
            .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("GET /slots?status=FREE → 200 filtered by status")
    void listSlots_filteredByStatus_returns200() throws Exception {
        var pageResponse = PageResponse.from(new PageImpl<>(List.of(freeSlot())));
        when(timeSlotService.listSlots(eq(CALENDAR_ID), eq(SlotStatus.FREE), any(), any(), any()))
            .thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/calendars/{calendarId}/slots", CALENDAR_ID)
                .param("status", "FREE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].status").value("FREE"));
    }

    // ── Availability ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /slots/availability → 200 with summary counts")
    void getAvailability_returns200() throws Exception {
        var availability = new AvailabilityResponse(
            CALENDAR_ID, start, end, 3L, 2L, 1L, 0L, List.of(freeSlot()));
        when(timeSlotService.getAvailability(eq(CALENDAR_ID), any(), any()))
            .thenReturn(availability);

        mockMvc.perform(get("/api/v1/calendars/{calendarId}/slots/availability", CALENDAR_ID)
                .param("from", start.toString())
                .param("to", end.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalSlots").value(3))
            .andExpect(jsonPath("$.freeSlots").value(2))
            .andExpect(jsonPath("$.busySlots").value(1))
            .andExpect(jsonPath("$.bookedSlots").value(0));
    }

    // ── Book Meeting ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("POST /slots/{slotId}/book → 201 when meeting is booked")
    void bookMeeting_returns201() throws Exception {
        var meeting = new MeetingResponse(MEETING_ID, "Team Sync", "Weekly sync",
            SLOT_ID, start, end, List.of("sarith@example.com"), Instant.now());
        when(meetingService.bookMeeting(eq(CALENDAR_ID), eq(SLOT_ID), any())).thenReturn(meeting);

        mockMvc.perform(post("/api/v1/calendars/{calendarId}/slots/{slotId}/book",
                        CALENDAR_ID, SLOT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"Team Sync","description":"Weekly sync","participants":["sarith@example.com"]}
                        """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(MEETING_ID.toString()))
            .andExpect(jsonPath("$.title").value("Team Sync"))
            .andExpect(jsonPath("$.participants[0]").value("sarith@example.com"));
    }

    @Test
    @DisplayName("POST /slots/{slotId}/book → 409 when slot is not FREE")
    void bookMeeting_slotNotFree_returns409() throws Exception {
        when(meetingService.bookMeeting(eq(CALENDAR_ID), eq(SLOT_ID), any()))
            .thenThrow(new BusinessException("Slot is not available for booking. Current status: BOOKED"));

        mockMvc.perform(post("/api/v1/calendars/{calendarId}/slots/{slotId}/book",
                        CALENDAR_ID, SLOT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"Team Sync"}
                        """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Slot is not available for booking. Current status: BOOKED"));
    }

    @Test
    @DisplayName("POST /slots/{slotId}/book → 400 when title is blank")
    void bookMeeting_blankTitle_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/calendars/{calendarId}/slots/{slotId}/book",
                        CALENDAR_ID, SLOT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":""}
                        """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.title").exists());
    }
}
