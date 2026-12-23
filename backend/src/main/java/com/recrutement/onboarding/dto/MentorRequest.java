package com.recrutement.onboarding.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record MentorRequest(@NotNull UUID mentorId) {
}
