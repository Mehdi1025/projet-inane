package com.recrutement.notification.dto;

import com.recrutement.notification.Notification;
import com.recrutement.notification.TypeNotification;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
		UUID id,
		TypeNotification type,
		String titre,
		String message,
		String lien,
		boolean lue,
		Instant createdAt) {

	public static NotificationResponse depuis(Notification notification) {
		return new NotificationResponse(
				notification.getId(),
				notification.getType(),
				notification.getTitre(),
				notification.getMessage(),
				notification.getLien(),
				notification.isLue(),
				notification.getCreatedAt());
	}

}