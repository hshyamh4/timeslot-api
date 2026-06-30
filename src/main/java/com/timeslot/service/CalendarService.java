package com.timeslot.service;

import com.timeslot.dto.response.CalendarResponse;
import com.timeslot.exception.ResourceNotFoundException;
import com.timeslot.repository.CalendarRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CalendarService {

    private final CalendarRepository calendarRepository;

    @Transactional(readOnly = true)
    public CalendarResponse getCalendar(UUID calendarId) {
        log.debug("Fetching calendar id={}", calendarId);
        return calendarRepository.findByIdWithOwner(calendarId)
            .map(calendar -> {
                log.debug("Found calendar id={} name='{}' ownerId={}", calendar.getId(), calendar.getName(), calendar.getOwner().getId());
                return new CalendarResponse(
                    calendar.getId(), calendar.getName(), calendar.getDescription(),
                    calendar.getOwner().getId(), calendar.getOwner().getEmail(),
                    calendar.getCreatedAt());
            })
            .orElseThrow(() -> new ResourceNotFoundException("Calendar", calendarId));
    }

    @Transactional(readOnly = true)
    public CalendarResponse getCalendarByUser(UUID userId) {
        log.debug("Fetching calendar for userId={}", userId);
        return calendarRepository.findByOwnerId(userId)
            .map(calendar -> {
                log.debug("Found calendar id={} name='{}' for userId={}", calendar.getId(), calendar.getName(), userId);
                return new CalendarResponse(
                    calendar.getId(), calendar.getName(), calendar.getDescription(),
                    calendar.getOwner().getId(), calendar.getOwner().getEmail(),
                    calendar.getCreatedAt());
            })
            .orElseThrow(() -> new ResourceNotFoundException("Calendar for user", userId));
    }
}
