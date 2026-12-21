package com.recrutement.notification;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

	@Mock
	private NotificationRepository notificationRepository;

	@Mock
	private CurrentUser currentUser;

	@InjectMocks
	private NotificationService notificationService;

	@Test
	void marquerCommeLueRefuseNotificationDunAutreUtilisateur() {
		UUID utilisateurCourant = UUID.randomUUID();
		UUID notificationId = UUID.randomUUID();

		when(currentUser.id()).thenReturn(utilisateurCourant);
		when(notificationRepository.findByIdAndDestinataire_Id(notificationId, utilisateurCourant))
				.thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> notificationService.marquerCommeLue(notificationId));
	}

}