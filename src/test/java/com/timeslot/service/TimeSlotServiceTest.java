package com.timeslot.service;

import com.timeslot.domain.enums.SlotStatus;
import com.timeslot.domain.model.Calendar;
import com.timeslot.domain.model.TimeSlot;
import com.timeslot.domain.model.User;
import com.timeslot.dto.request.CreateTimeSlotRequest;
import com.timeslot.dto.request.UpdateTimeSlotRequest;
import com.timeslot.exception.BusinessException;
import com.timeslot.exception.ResourceNotFoundException;
import com.timeslot.repository.CalendarRepository;
import com.timeslot.repository.TimeSlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TimeSlotServiceTest {

    @Mock private TimeSlotRepository timeSlotRepository;
    @Mock private CalendarRepository calendarRepository;

    @InjectMocks private TimeSlotService timeSlotService;

    private UUID calendarId;
    private Calendar calendar;

    @BeforeEach
    void setUp() {
        calendarId = UUID.randomUUID();
        var owner = User.builder().id(UUID.randomUUID()).email("test@test.com").name("Test").build();
        calendar = Calendar.builder().id(calendarId).name("Test Calendar").owner(owner).build();
    }

    @Test
    @DisplayName("Creates a FREE slot when no overlap exists")
    void createSlot_success() {
        var start = Instant.now().plus(1, ChronoUnit.HOURS);
        var end = start.plus(1, ChronoUnit.HOURS);
        var request = new CreateTimeSlotRequest(start, end);

        when(calendarRepository.findById(calendarId)).thenReturn(Optional.of(calendar));
        when(timeSlotRepository.existsOverlappingBusySlot(calendarId, start, end, null)).thenReturn(false);
        when(timeSlotRepository.save(any())).thenAnswer(inv -> {
            TimeSlot slot = inv.getArgument(0);
            slot = TimeSlot.builder()
                .id(UUID.randomUUID()).calendar(calendar)
                .startTime(start).endTime(end).status(SlotStatus.FREE).build();
            return slot;
        });

        var result = timeSlotService.createSlot(calendarId, request);

        assertThat(result).isNotNull();
        assertThat(result.status()).isEqualTo(SlotStatus.FREE);
        assertThat(result.startTime()).isEqualTo(start);
    }

    @Test
    @DisplayName("Rejects overlapping slot")
    void createSlot_overlap_throwsBusinessException() {
        var start = Instant.now().plus(1, ChronoUnit.HOURS);
        var end = start.plus(1, ChronoUnit.HOURS);
        var request = new CreateTimeSlotRequest(start, end);

        when(calendarRepository.findById(calendarId)).thenReturn(Optional.of(calendar));
        when(timeSlotRepository.existsOverlappingBusySlot(calendarId, start, end, null)).thenReturn(true);

        assertThatThrownBy(() -> timeSlotService.createSlot(calendarId, request))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("overlaps");
    }

    @Test
    @DisplayName("Cannot delete a BOOKED slot")
    void deleteSlot_booked_throwsBusinessException() {
        var slotId = UUID.randomUUID();
        var slot = TimeSlot.builder()
            .id(slotId).calendar(calendar).status(SlotStatus.BOOKED)
            .startTime(Instant.now()).endTime(Instant.now().plus(1, ChronoUnit.HOURS))
            .build();

        when(timeSlotRepository.findByIdWithMeeting(slotId)).thenReturn(Optional.of(slot));

        assertThatThrownBy(() -> timeSlotService.deleteSlot(calendarId, slotId))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("booked");
    }

    @Test
    @DisplayName("Calendar not found throws ResourceNotFoundException")
    void createSlot_calendarNotFound() {
        when(calendarRepository.findById(any())).thenReturn(Optional.empty());

        var start = Instant.now().plus(1, ChronoUnit.HOURS);
        var request = new CreateTimeSlotRequest(start, start.plus(1, ChronoUnit.HOURS));

        assertThatThrownBy(() -> timeSlotService.createSlot(UUID.randomUUID(), request))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Cannot set status to BOOKED directly via update")
    void updateSlot_cannotSetBookedDirectly() {
        var slotId = UUID.randomUUID();
        var slot = TimeSlot.builder()
            .id(slotId).calendar(calendar).status(SlotStatus.FREE)
            .startTime(Instant.now().plus(1, ChronoUnit.HOURS))
            .endTime(Instant.now().plus(2, ChronoUnit.HOURS))
            .build();

        when(timeSlotRepository.findByIdWithMeeting(slotId)).thenReturn(Optional.of(slot));

        var request = new UpdateTimeSlotRequest(null, null, SlotStatus.BOOKED);

        assertThatThrownBy(() -> timeSlotService.updateSlot(calendarId, slotId, request))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("BOOKED");
    }
}
