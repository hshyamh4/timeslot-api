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
            throw new BusinessException("Time slot overlaps with an existing busy or booked slot");
        }

        var slot = TimeSlot.builder()
            .calendar(calendar)
            .startTime(request.startTime())
            .endTime(request.endTime())
            .status(SlotStatus.FREE)
            .build();

        slot = timeSlotRepository.save(slot);
        log.info("Created time slot {} for calendar {}", slot.getId(), calendarId);
        return toResponse(slot);
    }

    @Transactional(readOnly = true)
    public TimeSlotResponse getSlot(UUID calendarId, UUID slotId) {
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
            throw new BusinessException("Cannot modify a booked slot. Cancel the meeting first.");
        }
        if (request.status() == SlotStatus.BOOKED && slot.getMeeting() == null) {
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
                throw new BusinessException("Updated time overlaps with an existing busy or booked slot");
            }
        }

        slot.setStartTime(newStart);
        slot.setEndTime(newEnd);
        slot.setStatus(request.status());
        slot = timeSlotRepository.save(slot);
        log.info("Updated time slot {}", slotId);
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
            throw new BusinessException("Cannot delete a booked slot. Cancel the meeting first.");
        }
        timeSlotRepository.delete(slot);
        log.info("Deleted time slot {}", slotId);
    }

    @Transactional(readOnly = true)
    public PageResponse<TimeSlotResponse> listSlots(UUID calendarId, SlotStatus status,
                                                     Instant from, Instant to, Pageable pageable) {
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
        calendarRepository.findById(calendarId)
            .orElseThrow(() -> new ResourceNotFoundException("Calendar", calendarId));

        List<TimeSlot> allSlots = timeSlotRepository
            .findByCalendarAndTimeRange(calendarId, from, to, Pageable.unpaged())
            .getContent();

        long free   = allSlots.stream().filter(s -> s.getStatus() == SlotStatus.FREE).count();
        long busy   = allSlots.stream().filter(s -> s.getStatus() == SlotStatus.BUSY).count();
        long booked = allSlots.stream().filter(s -> s.getStatus() == SlotStatus.BOOKED).count();

        List<TimeSlotResponse> responses = allSlots.stream()
            .map(this::toResponse)
            .collect(Collectors.toList());

        return new AvailabilityResponse(calendarId, from, to, allSlots.size(), free, busy, booked, responses);
    }

    public TimeSlotResponse toResponse(TimeSlot slot) {
        MeetingResponse meetingResponse = null;
        if (slot.getMeeting() != null) {
            var m = slot.getMeeting();
            meetingResponse = new MeetingResponse(
                m.getId(), m.getTitle(), m.getDescription(),
                slot.getId(), slot.getStartTime(), slot.getEndTime(),
                m.getParticipants(), m.getCreatedAt()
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
