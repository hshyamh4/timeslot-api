package com.timeslot.service;

import com.timeslot.domain.enums.SlotStatus;
import com.timeslot.domain.model.*;
import com.timeslot.dto.request.BookMeetingRequest;
import com.timeslot.exception.BusinessException;
import com.timeslot.exception.ResourceNotFoundException;
import com.timeslot.repository.CalendarRepository;
import com.timeslot.repository.MeetingRepository;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MeetingServiceTest {

    @Mock private MeetingRepository meetingRepository;
    @Mock private TimeSlotRepository timeSlotRepository;
    @Mock private CalendarRepository calendarRepository;

    @InjectMocks private MeetingService meetingService;

    private UUID calendarId;
    private Calendar calendar;
    private TimeSlot freeSlot;

    @BeforeEach
    void setUp() {
        calendarId = UUID.randomUUID();
        var owner = User.builder().id(UUID.randomUUID()).email("test@test.com").name("Test").build();
        calendar = Calendar.builder().id(calendarId).name("Test Calendar").owner(owner).build();

        freeSlot = TimeSlot.builder()
            .id(UUID.randomUUID())
            .calendar(calendar)
            .startTime(Instant.now().plus(1, ChronoUnit.HOURS))
            .endTime(Instant.now().plus(2, ChronoUnit.HOURS))
            .status(SlotStatus.FREE)
            .build();
    }

    @Test
    @DisplayName("Books meeting on FREE slot successfully")
    void bookMeeting_success() {
        var request = new BookMeetingRequest("Team Sync", "Weekly sync", List.of("sarith@test.com"));

        when(timeSlotRepository.findByIdWithMeeting(freeSlot.getId())).thenReturn(Optional.of(freeSlot));
        when(timeSlotRepository.save(any())).thenReturn(freeSlot);

        var result = meetingService.bookMeeting(calendarId, freeSlot.getId(), request);

        assertThat(result).isNotNull();
        assertThat(result.title()).isEqualTo("Team Sync");
        assertThat(freeSlot.getStatus()).isEqualTo(SlotStatus.BOOKED);
        verify(timeSlotRepository).save(freeSlot);
    }

    @Test
    @DisplayName("Cannot book a BUSY slot")
    void bookMeeting_busySlot_throws() {
        freeSlot.setStatus(SlotStatus.BUSY);
        var request = new BookMeetingRequest("Meeting", null, null);

        when(timeSlotRepository.findByIdWithMeeting(freeSlot.getId())).thenReturn(Optional.of(freeSlot));

        assertThatThrownBy(() -> meetingService.bookMeeting(calendarId, freeSlot.getId(), request))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("not available");
    }

    @Test
    @DisplayName("Cannot book an already BOOKED slot")
    void bookMeeting_alreadyBooked_throws() {
        freeSlot.setStatus(SlotStatus.BOOKED);
        var request = new BookMeetingRequest("Another Meeting", null, null);

        when(timeSlotRepository.findByIdWithMeeting(freeSlot.getId())).thenReturn(Optional.of(freeSlot));

        assertThatThrownBy(() -> meetingService.bookMeeting(calendarId, freeSlot.getId(), request))
            .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Cancel meeting reverts slot to FREE")
    void cancelMeeting_success() {
        freeSlot.setStatus(SlotStatus.BOOKED);
        var meeting = Meeting.builder()
            .id(UUID.randomUUID())
            .title("Test Meeting")
            .timeSlot(freeSlot)
            .build();
        freeSlot.setMeeting(meeting);

        when(meetingRepository.findById(meeting.getId())).thenReturn(Optional.of(meeting));

        meetingService.cancelMeeting(calendarId, meeting.getId());

        assertThat(freeSlot.getStatus()).isEqualTo(SlotStatus.FREE);
        assertThat(freeSlot.getMeeting()).isNull();
        verify(meetingRepository).delete(meeting);
    }

    @Test
    @DisplayName("Meeting not found throws ResourceNotFoundException")
    void getMeeting_notFound() {
        var id = UUID.randomUUID();
        when(meetingRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> meetingService.getMeeting(calendarId, id))
            .isInstanceOf(ResourceNotFoundException.class);
    }
}
