package com.timeslot.service;

import com.timeslot.dto.response.CalendarResponse;
import com.timeslot.exception.ResourceNotFoundException;
import com.timeslot.repository.CalendarRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CalendarService {

    private final CalendarRepository calendarRepository;

    @Transactional(readOnly = true)
    public CalendarResponse getCalendar(UUID calendarId) {
        return calendarRepository.findByIdWithOwner(calendarId)
            .map(c -> new CalendarResponse(
                c.getId(), c.getName(), c.getDescription(),
                c.getOwner().getId(), c.getOwner().getEmail(),
                c.getCreatedAt()))
            .orElseThrow(() -> new ResourceNotFoundException("Calendar", calendarId));
    }

    @Transactional(readOnly = true)
    public CalendarResponse getCalendarByUser(UUID userId) {
        return calendarRepository.findByOwnerId(userId)
            .map(c -> new CalendarResponse(
                c.getId(), c.getName(), c.getDescription(),
                c.getOwner().getId(), c.getOwner().getEmail(),
                c.getCreatedAt()))
            .orElseThrow(() -> new ResourceNotFoundException("Calendar for user", userId));
    }
}
