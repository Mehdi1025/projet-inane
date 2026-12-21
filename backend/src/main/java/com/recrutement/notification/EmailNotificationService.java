package com.recrutement.notification;

import com.recrutement.utilisateur.Utilisateur;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailNotificationService {

	private final JavaMailSender mailSender;
	private final TemplateEngine templateEngine;

	@Value("${spring.mail.username:noreply@recrutement.local}")
	private String expediteur;

	@Async("taskExecutor")
	public void envoyer(Utilisateur destinataire, TypeNotification type, String titre, String message, String lien) {
		try {
			String template = modelePour(type);
			Context context = new Context(Locale.FRENCH);
			context.setVariables(Map.of(
					"prenom", destinataire.getPrenom(),
					"titre", titre,
					"message", message,
					"lien", lien != null ? lien : ""));

			String corpsHtml = templateEngine.process("mail/" + template, context);

			MimeMessage mimeMessage = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, StandardCharsets.UTF_8.name());
			helper.setFrom(expediteur);
			helper.setTo(destinataire.getEmail());
			helper.setSubject(titre);
			helper.setText(corpsHtml, true);
			mailSender.send(mimeMessage);
		}
		catch (MessagingException ex) {
			log.error(
					"Échec d'envoi e-mail notification type={} destinataire={}",
					type,
					destinataire.getEmail(),
					ex);
		}
		catch (Exception ex) {
			log.error(
					"Erreur inattendue lors de l'envoi e-mail notification type={} destinataire={}",
					type,
					destinataire.getEmail(),
					ex);
		}
	}

	private static String modelePour(TypeNotification type) {
		return switch (type) {
			case CANDIDATURE_RECUE -> "candidature-recue";
			case CANDIDATURE_ACCEPTEE -> "candidature-acceptee";
			case CANDIDATURE_REFUSEE -> "candidature-refusee";
			case ENTRETIEN_PLANIFIE -> "entretien-planifie";
			case ENTRETIEN_MODIFIE -> "entretien-modifie";
			case TEST_A_PASSER -> "test-a-passer";
		};
	}

}