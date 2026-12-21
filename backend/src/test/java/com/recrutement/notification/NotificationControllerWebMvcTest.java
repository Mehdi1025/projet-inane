package com.recrutement.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.recrutement.common.exception.GlobalExceptionHandler;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.config.JwtAuthenticationConfig;
import com.recrutement.config.JwtConfig;
import com.recrutement.config.SecurityConfig;
import com.recrutement.notification.dto.NotificationResponse;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = NotificationController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtAuthenticationConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class NotificationControllerWebMvcTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private NotificationService notificationService;

	@Test
	void listeSansTokenRetourne401() throws Exception {
		mockMvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
	}

	@Test
	void listeRetourneLesNotifications() throws Exception {
		UUID id = UUID.randomUUID();
		var notif = new NotificationResponse(
				id,
				TypeNotification.CANDIDATURE_RECUE,
				"Titre",
				"Message",
				"/lien",
				false,
				Instant.now());

		when(notificationService.lister(any())).thenReturn(new PageImpl<>(java.util.List.of(notif)));

		mockMvc.perform(get("/api/notifications")
						.with(jwt()
								.jwt(j -> j.subject(UUID.randomUUID().toString())
										.claim("email", "user@demo.fr")
										.claim("role", "CANDIDAT"))
								.authorities(
										new org.springframework.security.core.authority.SimpleGrantedAuthority(
												"ROLE_CANDIDAT"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(id.toString()));
	}

	@Test
	void marquerLueNotificationAutreUtilisateurRetourne404() throws Exception {
		UUID notificationId = UUID.randomUUID();
		when(notificationService.marquerCommeLue(eq(notificationId)))
				.thenThrow(new NotFoundException("Notification introuvable."));

		mockMvc.perform(patch("/api/notifications/{id}/lue", notificationId)
						.with(jwt()
								.jwt(j -> j.subject(UUID.randomUUID().toString())
										.claim("email", "autre@demo.fr")
										.claim("role", "CANDIDAT"))
								.authorities(
										new org.springframework.security.core.authority.SimpleGrantedAuthority(
												"ROLE_CANDIDAT"))))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

}