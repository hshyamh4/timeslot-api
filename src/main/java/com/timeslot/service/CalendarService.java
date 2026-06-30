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
            .map(c -> {
                log.debug("Found calendar id={} name='{}' ownerId={}", c.getId(), c.getName(), c.getOwner().getId());
                return new CalendarResponse(
                    c.getId(), c.getName(), c.getDescription(),
                    c.getOwner().getId(), c.getOwner().getEmail(),
                    c.getCreatedAt());
            })
            .orElseThrow(() -> new ResourceNotFoundException("Calendar", calendarId));
    }

    @Transactional(readOnly = true)
    public CalendarResponse getCalendarByUser(UUID userId) {
        log.debug("Fetching calendar for userId={}", userId);
        return calendarRepository.findByOwnerId(userId)
            .map(c -> {
                log.debug("Found calendar id={} name='{}' for userId={}", c.getId(), c.getName(), userId);
                return new CalendarResponse(
                    c.getId(), c.getName(), c.getDescription(),
                    c.getOwner().getId(), c.getOwner().getEmail(),
                    c.getCreatedAt());
            })
            .orElseThrow(() -> new ResourceNotFoundException("Calendar for user", userId));
    }
}
