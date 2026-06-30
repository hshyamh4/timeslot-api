package com.timeslot.service;

import com.timeslot.domain.enums.SlotStatus;
import com.timeslot.domain.model.TimeSlot;
import com.timeslot.dto.request.CreateTimeSlotRequest;
import com.timeslot.dto.request.UpdateTimeSlotRequest;
import com.timeslot.dto.response.*;
import com.timeslot.exception.BusinessException;
import com.timeslot.exception.ResourceNotFoundException;
import com.timeslot.repository.CalendarRepository;
import com.timeslot.repository.TimeSlotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TimeSlotService {

    private final TimeSlotRepository timeSlotRepository;
    private final CalendarRepository calendarRepository;

    @Transactional
    public TimeSlotResponse createSlot(UUID calendarId, CreateTimeSlotRequest request) {
        var calendar = calendarRepository.findById(calendarId)
            .orElseThrow(() -> new ResourceNotFoundException("Calendar", calendarId));

        boolean overlap = timeSlotRepository.existsOverlappingBusySlot(
            calendarId, request.startTime(), request.endTime(), null);
        if (overlap) {
            log.warn("Rejected slot creation — overlap detected calendarId={} start={} end={}",
                calendarId, request.startTime(), request.endTime());
            throw new BusinessException("Time slot overlaps with an existing busy or booked slot");
        }

        var slot = TimeSlot.builder()
            .calendar(calendar)
            .startTime(request.startTime())
            .endTime(request.endTime())
            .status(SlotStatus.FREE)
            .build();

        slot = timeSlotRepository.save(slot);
        log.info("Created time slot id={} calendarId={} start={} end={} status={}",
            slot.getId(), calendarId, slot.getStartTime(), slot.getEndTime(), slot.getStatus());
        return toResponse(slot);
    }

    @Transactional(readOnly = true)
    public TimeSlotResponse getSlot(UUID calendarId, UUID slotId) {
        log.debug("Fetching slot id={} calendarId={}", slotId, calendarId);
        var slot = timeSlotRepository.findByIdWithMeeting(slotId)
            .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId));
        if (!slot.getCalendar().getId().equals(calendarId)) {
            throw new ResourceNotFoundException("TimeSlot", slotId);
        }
        return toResponse(slot);
    }

    @Transactional
    public TimeSlotResponse updateSlot(UUID calendarId, UUID slotId, UpdateTimeSlotRequest request) {
        var slot = timeSlotRepository.findByIdWithMeeting(slotId)
            .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId));

        if (!slot.getCalendar().getId().equals(calendarId)) {
            throw new ResourceNotFoundException("TimeSlot", slotId);
        }
        if (slot.getStatus() == SlotStatus.BOOKED) {
            log.warn("Rejected slot update — slot is BOOKED slotId={} calendarId={}", slotId, calendarId);
            throw new BusinessException("Cannot modify a booked slot. Cancel the meeting first.");
        }
        if (request.status() == SlotStatus.BOOKED && slot.getMeeting() == null) {
            log.warn("Rejected direct BOOKED status assignment — no meeting on slotId={}", slotId);
            throw new BusinessException("Cannot set status to BOOKED directly — book a meeting instead");
        }

        Instant newStart = request.startTime() != null ? request.startTime() : slot.getStartTime();
        Instant newEnd   = request.endTime()   != null ? request.endTime()   : slot.getEndTime();

        if (!newEnd.isAfter(newStart)) {
            throw new IllegalArgumentException("endTime must be after startTime");
        }

        if (request.startTime() != null || request.endTime() != null) {
            boolean overlap = timeSlotRepository.existsOverlappingBusySlot(
                calendarId, newStart, newEnd, slotId);
            if (overlap) {
                log.warn("Rejected slot update — overlap detected slotId={} newStart={} newEnd={}",
                    slotId, newStart, newEnd);
                throw new BusinessException("Updated time overlaps with an existing busy or booked slot");
            }
        }

        SlotStatus oldStatus = slot.getStatus();
        slot.setStartTime(newStart);
        slot.setEndTime(newEnd);
        slot.setStatus(request.status());
        slot = timeSlotRepository.save(slot);
        log.info("Updated slot id={} calendarId={} status={}→{} start={} end={}",
            slotId, calendarId, oldStatus, slot.getStatus(), slot.getStartTime(), slot.getEndTime());
        return toResponse(slot);
    }

    @Transactional
    public void deleteSlot(UUID calendarId, UUID slotId) {
        var slot = timeSlotRepository.findByIdWithMeeting(slotId)
            .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId));
        if (!slot.getCalendar().getId().equals(calendarId)) {
            throw new ResourceNotFoundException("TimeSlot", slotId);
        }
        if (slot.getStatus() == SlotStatus.BOOKED) {
            log.warn("Rejected slot deletion — slot is BOOKED slotId={} calendarId={}", slotId, calendarId);
            throw new BusinessException("Cannot delete a booked slot. Cancel the meeting first.");
        }
        timeSlotRepository.delete(slot);
        log.info("Deleted slot id={} calendarId={} start={} end={} status={}",
            slotId, calendarId, slot.getStartTime(), slot.getEndTime(), slot.getStatus());
    }

    @Transactional(readOnly = true)
    public PageResponse<TimeSlotResponse> listSlots(UUID calendarId, SlotStatus status,
                                                     Instant from, Instant to, Pageable pageable) {
        log.debug("Listing slots calendarId={} status={} from={} to={} page={} size={}",
            calendarId, status, from, to, pageable.getPageNumber(), pageable.getPageSize());
        calendarRepository.findById(calendarId)
            .orElseThrow(() -> new ResourceNotFoundException("Calendar", calendarId));

        // Default range: now → +30 days when not provided
        Instant resolvedFrom = from != null ? from : Instant.now().truncatedTo(ChronoUnit.DAYS);
        Instant resolvedTo   = to   != null ? to   : resolvedFrom.plus(30, ChronoUnit.DAYS);

        Page<TimeSlot> page;
        if (status != null) {
            page = timeSlotRepository.findByCalendarAndStatusAndTimeRange(
                calendarId, status, resolvedFrom, resolvedTo, pageable);
        } else {
            page = timeSlotRepository.findByCalendarAndTimeRange(
                calendarId, resolvedFrom, resolvedTo, pageable);
        }

        return PageResponse.from(page.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailability(UUID calendarId, Instant from, Instant to) {
        log.debug("Availability query calendarId={} from={} to={}", calendarId, from, to);
        calendarRepository.findById(calendarId)
            .orElseThrow(() -> new ResourceNotFoundException("Calendar", calendarId));

        List<TimeSlot> allSlots = timeSlotRepository
            .findByCalendarAndTimeRange(calendarId, from, to, Pageable.unpaged())
            .getContent();

        long free   = allSlots.stream().filter(timeSlot -> timeSlot.getStatus() == SlotStatus.FREE).count();
        long busy   = allSlots.stream().filter(timeSlot -> timeSlot.getStatus() == SlotStatus.BUSY).count();
        long booked = allSlots.stream().filter(timeSlot -> timeSlot.getStatus() == SlotStatus.BOOKED).count();

        log.info("Availability result calendarId={} from={} to={} total={} free={} busy={} booked={}",
            calendarId, from, to, allSlots.size(), free, busy, booked);

        List<TimeSlotResponse> responses = allSlots.stream()
            .map(this::toResponse)
            .collect(Collectors.toList());

        return new AvailabilityResponse(calendarId, from, to, allSlots.size(), free, busy, booked, responses);
    }

    private TimeSlotResponse toResponse(TimeSlot slot) {
        MeetingResponse meetingResponse = null;
        if (slot.getMeeting() != null) {
            var meeting = slot.getMeeting();
            meetingResponse = new MeetingResponse(
                meeting.getId(), meeting.getTitle(), meeting.getDescription(),
                slot.getId(), slot.getStartTime(), slot.getEndTime(),
                meeting.getParticipants(), meeting.getCreatedAt()
            );
        }
        return new TimeSlotResponse(
            slot.getId(),
            slot.getCalendar().getId(),
            slot.getStartTime(),
            slot.getEndTime(),
            slot.getStatus(),
            meetingResponse,
            slot.getCreatedAt(),
            slot.getUpdatedAt()
        );
    }
}
