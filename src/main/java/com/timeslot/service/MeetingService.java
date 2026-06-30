package com.timeslot.service;

import com.timeslot.domain.enums.SlotStatus;
import com.timeslot.domain.model.Meeting;
import com.timeslot.dto.request.BookMeetingRequest;
import com.timeslot.dto.response.MeetingResponse;
import com.timeslot.dto.response.PageResponse;
import com.timeslot.exception.BusinessException;
import com.timeslot.exception.ResourceNotFoundException;
import com.timeslot.repository.CalendarRepository;
import com.timeslot.repository.MeetingRepository;
import com.timeslot.repository.TimeSlotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final CalendarRepository calendarRepository;

    /**
     * Converts a FREE time slot into a meeting (BOOKED status).
     * Uses optimistic locking (@Version on TimeSlot) to prevent double-booking
     * under concurrent requests (hundreds of users scenario).
     */
    @Transactional
    public MeetingResponse bookMeeting(UUID calendarId, UUID slotId, BookMeetingRequest request) {
        var slot = timeSlotRepository.findByIdWithMeeting(slotId)
            .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId));

        if (!slot.getCalendar().getId().equals(calendarId)) {
            throw new ResourceNotFoundException("TimeSlot", slotId);
        }

        if (slot.getStatus() != SlotStatus.FREE) {
            log.warn("Rejected booking — slot not FREE slotId={} currentStatus={} calendarId={}",
                slotId, slot.getStatus(), calendarId);
            throw new BusinessException(
                "Slot is not available for booking. Current status: " + slot.getStatus());
        }

        List<String> participants = request.participants() != null ? request.participants() : Collections.emptyList();
        var meeting = Meeting.builder()
            .title(request.title())
            .description(request.description())
            .participants(participants)
            .timeSlot(slot)
            .build();

        // Mark the slot as booked — optimistic lock will throw if concurrent modification
        slot.setStatus(SlotStatus.BOOKED);
        slot.setMeeting(meeting);

        timeSlotRepository.save(slot);  // cascades to meeting
        log.info("Booked meeting id={} title='{}' slotId={} calendarId={} start={} end={} participants={}",
            meeting.getId(), meeting.getTitle(), slotId, calendarId,
            slot.getStartTime(), slot.getEndTime(), participants.size());

        return toResponse(meeting, slot.getStartTime(), slot.getEndTime());
    }

    @Transactional(readOnly = true)
    public MeetingResponse getMeeting(UUID calendarId, UUID meetingId) {
        log.debug("Fetching meeting id={} calendarId={}", meetingId, calendarId);
        var meeting = meetingRepository.findById(meetingId)
            .orElseThrow(() -> new ResourceNotFoundException("Meeting", meetingId));

        if (!meeting.getTimeSlot().getCalendar().getId().equals(calendarId)) {
            throw new ResourceNotFoundException("Meeting", meetingId);
        }

        return toResponse(meeting, meeting.getTimeSlot().getStartTime(), meeting.getTimeSlot().getEndTime());
    }

    @Transactional
    public void cancelMeeting(UUID calendarId, UUID meetingId) {
        var meeting = meetingRepository.findById(meetingId)
            .orElseThrow(() -> new ResourceNotFoundException("Meeting", meetingId));

        var slot = meeting.getTimeSlot();
        if (!slot.getCalendar().getId().equals(calendarId)) {
            throw new ResourceNotFoundException("Meeting", meetingId);
        }

        // Revert the slot to FREE
        slot.setStatus(SlotStatus.FREE);
        slot.setMeeting(null);
        timeSlotRepository.save(slot);
        meetingRepository.delete(meeting);

        log.info("Cancelled meeting id={} title='{}' slotId={} calendarId={} — slot is now FREE",
            meetingId, meeting.getTitle(), slot.getId(), calendarId);
    }

    @Transactional(readOnly = true)
    public PageResponse<MeetingResponse> listMeetings(UUID calendarId, Instant from, Instant to, Pageable pageable) {
        log.debug("Listing meetings calendarId={} from={} to={} page={} size={}",
            calendarId, from, to, pageable.getPageNumber(), pageable.getPageSize());
        calendarRepository.findById(calendarId)
            .orElseThrow(() -> new ResourceNotFoundException("Calendar", calendarId));

        Page<Meeting> page = meetingRepository.findByCalendarAndTimeRange(calendarId, from, to, pageable);
        return PageResponse.from(page.map(meeting ->
            toResponse(meeting, meeting.getTimeSlot().getStartTime(), meeting.getTimeSlot().getEndTime())));
    }

    private MeetingResponse toResponse(Meeting meeting, Instant startTime, Instant endTime) {
        return new MeetingResponse(
            meeting.getId(),
            meeting.getTitle(),
            meeting.getDescription(),
            meeting.getTimeSlot().getId(),
            startTime,
            endTime,
            meeting.getParticipants(),
            meeting.getCreatedAt()
        );
    }
}
