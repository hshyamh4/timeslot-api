package com.timeslot.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BookMeetingRequest(
    @NotBlank @Size(max = 200) String title,
    @Size(max = 1000) String description,
    @Size(max = 50) List<@Email String> participants
) {}
