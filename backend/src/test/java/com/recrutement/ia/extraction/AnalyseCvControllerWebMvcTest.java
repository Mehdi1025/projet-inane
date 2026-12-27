package com.recrutement.ia.extraction;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.recrutement.common.exception.GlobalExceptionHandler;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.config.JwtAuthenticationConfig;
import com.recrutement.config.JwtConfig;
import com.recrutement.config.SecurityConfig;
import com.recrutement.ia.StatutAnalyseCv;
import com.recrutement.ia.extraction.dto.AnalyseCvResponse;
import com.recrutement.support.Jetons;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AnalyseCvController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtAuthenticationConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class AnalyseCvControllerWebMvcTest {

	@Autowired private MockMvc mockMvc;
	@MockitoBean private AnalyseCvService analyseCvService;

	private final UUID candidatureId = UUID.randomUUID();

	@Test
	void obtenirAnalyseCvEnTantQueRecruteur() throws Exception {
		var reponse =
				new AnalyseCvResponse(
						StatutAnalyseCv.EN_ATTENTE,
						List.of(),
						List.of(),
						List.of(),
						Instant.parse("2026-01-01T00:00:00Z"));
		when(analyseCvService.obtenir(eq(candidatureId))).thenReturn(reponse);

		mockMvc.perform(get("/api/candidatures/{id}/analyse-cv", candidatureId).with(Jetons.role("RECRUTEUR")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
				.andExpect(jsonPath("$.texteBrut").doesNotExist());
	}

	@Test
	void obtenirSansAnalyseRetourne404() throws Exception {
		when(analyseCvService.obtenir(eq(candidatureId)))
				.thenThrow(new NotFoundException("Analyse pas encore disponible."));

		mockMvc.perform(get("/api/candidatures/{id}/analyse-cv", candidatureId).with(Jetons.role("RECRUTEUR")))
				.andExpect(status().isNotFound());
	}

	@Test
	void obtenirAnalyseCvSansJetonEstRefuse() throws Exception {
		mockMvc.perform(get("/api/candidatures/{id}/analyse-cv", candidatureId))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void obtenirAnalyseCvEnTantQueCandidatEstInterdit() throws Exception {
		mockMvc.perform(get("/api/candidatures/{id}/analyse-cv", candidatureId).with(Jetons.role("CANDIDAT")))
				.andExpect(status().isForbidden());
	}

	@Test
	void relancerAnalyseCvEnTantQueCandidatEstInterdit() throws Exception {
		mockMvc.perform(
						post("/api/candidatures/{id}/analyse-cv/relancer", candidatureId)
								.with(Jetons.role("CANDIDAT")))
				.andExpect(status().isForbidden());
	}

	@Test
	void relancerAnalyseCvEnTantQueRh() throws Exception {
		var reponse =
				new AnalyseCvResponse(
						StatutAnalyseCv.TERMINEE,
						List.of("Java"),
						List.of(),
						List.of(),
						Instant.parse("2026-01-01T00:00:00Z"));
		when(analyseCvService.relancer(eq(candidatureId))).thenReturn(reponse);

		mockMvc.perform(
						post("/api/candidatures/{id}/analyse-cv/relancer", candidatureId)
								.with(Jetons.role("RH")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statut").value("TERMINEE"))
				.andExpect(jsonPath("$.competences[0]").value("Java"));

		verify(analyseCvService).relancer(candidatureId);
	}
}