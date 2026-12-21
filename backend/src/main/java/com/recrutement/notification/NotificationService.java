package com.recrutement.notification;

import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.notification.dto.NotificationResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

	private final NotificationRepository notificationRepository;
	private final CurrentUser currentUser;

	@Transactional(readOnly = true)
	public Page<NotificationResponse> lister(Pageable pageable) {
		UUID utilisateurId = currentUser.id();
		return notificationRepository
				.findByDestinataire_IdOrderByCreatedAtDesc(utilisateurId, pageable)
				.map(NotificationResponse::depuis);
	}

	@Transactional(readOnly = true)
	public long compterNonLues() {
		return notificationRepository.countByDestinataire_IdAndLueFalse(currentUser.id());
	}

	@Transactional
	public NotificationResponse marquerCommeLue(UUID notificationId) {
		Notification notification = notificationPourUtilisateurCourant(notificationId);
		notification.setLue(true);
		return NotificationResponse.depuis(notification);
	}

	@Transactional
	public void toutMarquerCommeLu() {
		notificationRepository.marquerToutesCommeLues(currentUser.id());
	}

	private Notification notificationPourUtilisateurCourant(UUID notificationId) {
		return notificationRepository
				.findByIdAndDestinataire_Id(notificationId, currentUser.id())
				.orElseThrow(() -> new NotFoundException("Notification introuvable."));
	}

}