package com.recrutement.notification;

import com.recrutement.notification.dto.NombreNonLuesResponse;
import com.recrutement.notification.dto.NotificationResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

	private final NotificationService notificationService;

	@GetMapping
	public Page<NotificationResponse> lister(@PageableDefault(size = 20) Pageable pageable) {
		return notificationService.lister(pageable);
	}

	@GetMapping("/non-lues/nombre")
	public NombreNonLuesResponse nombreNonLues() {
		return new NombreNonLuesResponse(notificationService.compterNonLues());
	}

	@PatchMapping("/{id}/lue")
	public NotificationResponse marquerLue(@PathVariable UUID id) {
		return notificationService.marquerCommeLue(id);
	}

	@PatchMapping("/tout-lire")
	public void toutMarquerLu() {
		notificationService.toutMarquerCommeLu();
	}

}