package com.recrutement.auth.dto;

import com.recrutement.utilisateur.dto.UtilisateurResponse;

public record AuthResponse(String token, UtilisateurResponse utilisateur) {
}