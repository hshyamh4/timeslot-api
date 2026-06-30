package com.timeslot.service;

import com.timeslot.domain.model.Calendar;
import com.timeslot.domain.model.User;
import com.timeslot.dto.request.CreateUserRequest;
import com.timeslot.dto.response.UserResponse;
import com.timeslot.exception.BusinessException;
import com.timeslot.exception.ResourceNotFoundException;
import com.timeslot.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            log.warn("Rejected user creation — email already registered: {}", maskEmail(request.email()));
            throw new BusinessException("User already exists with email: " + request.email());
        }

        // Create user with their personal calendar automatically
        var user = User.builder()
            .email(request.email())
            .name(request.name())
            .build();

        var calendar = Calendar.builder()
            .name(request.name() + "'s Calendar")
            .description("Personal calendar for " + request.email())
            .owner(user)
            .build();

        user.setCalendar(calendar);
        user = userRepository.save(user);

        log.info("Created user id={} name='{}' email={} calendarId={}",
            user.getId(), user.getName(), maskEmail(user.getEmail()), calendar.getId());
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(UUID userId) {
        log.debug("Fetching user id={}", userId);
        return userRepository.findByIdWithCalendar(userId)
            .map(this::toResponse)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> listUsers(Pageable pageable) {
        log.debug("Listing users page={} size={}", pageable.getPageNumber(), pageable.getPageSize());
        return userRepository.findAll(pageable).map(this::toResponse);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
            user.getId(),
            user.getEmail(),
            user.getName(),
            user.getCalendar() != null ? user.getCalendar().getId() : null,
            user.getCreatedAt()
        );
    }

    // syam@example.com → s***@example.com
    // sy@example.com   → ***@example.com  (too short to reveal any char safely)
    private static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 0) return "***";
        if (at <= 2) return "***" + email.substring(at);
        return email.charAt(0) + "***" + email.substring(at);
    }
}
