package com.recrutement.utilisateur.dto;

import com.recrutement.utilisateur.Role;
import jakarta.validation.constraints.NotNull;

public record ChangerRoleRequest(@NotNull Role role) {
}