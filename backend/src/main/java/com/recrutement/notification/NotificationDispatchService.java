package com.recrutement.notification;

import com.recrutement.utilisateur.Utilisateur;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationDispatchService {

	private final NotificationRepository notificationRepository;
	private final EmailNotificationService emailNotificationService;

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void envoyer(
			Utilisateur destinataire,
			TypeNotification type,
			String titre,
			String message,
			String lien) {
		Notification notification = new Notification();
		notification.setDestinataire(destinataire);
		notification.setType(type);
		notification.setTitre(titre);
		notification.setMessage(message);
		notification.setLien(lien);
		notification.setLue(false);
		notificationRepository.save(notification);
		emailNotificationService.envoyer(destinataire, type, titre, message, lien);
	}

}