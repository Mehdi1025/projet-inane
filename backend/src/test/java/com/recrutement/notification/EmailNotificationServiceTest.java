package com.recrutement.notification;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import com.recrutement.utilisateur.Utilisateur;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.TemplateEngine;

@ExtendWith(MockitoExtension.class)
class EmailNotificationServiceTest {

	@Mock
	private JavaMailSender mailSender;

	@Mock
	private TemplateEngine templateEngine;

	@InjectMocks
	private EmailNotificationService service;

	@BeforeEach
	void configure() {
		ReflectionTestUtils.setField(service, "expediteur", "test@mailtrap.io");
	}

	@Test
	void echecSmtpNePropagePasException() {
		Utilisateur destinataire = new Utilisateur();
		destinataire.setId(UUID.randomUUID());
		destinataire.setEmail("candidat@demo.fr");
		destinataire.setPrenom("Camille");

		when(templateEngine.process(any(String.class), any())).thenReturn("<p>test</p>");
		when(mailSender.createMimeMessage()).thenReturn(new jakarta.mail.internet.MimeMessage((jakarta.mail.Session) null));
		doThrow(new org.springframework.mail.MailSendException("SMTP indisponible")).when(mailSender).send(any(jakarta.mail.internet.MimeMessage.class));

		assertDoesNotThrow(() -> service.envoyer(
				destinataire,
				TypeNotification.CANDIDATURE_RECUE,
				"Titre",
				"Message",
				"http://localhost:5173"));
	}

}