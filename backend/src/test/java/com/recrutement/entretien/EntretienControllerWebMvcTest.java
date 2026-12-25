package com.recrutement.entretien;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.recrutement.common.exception.GlobalExceptionHandler;
import com.recrutement.config.JwtAuthenticationConfig;
import com.recrutement.config.JwtConfig;
import com.recrutement.config.SecurityConfig;
import com.recrutement.support.Jetons;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** A3 : calendrier pour la RH et les recruteurs, « mes entretiens » pour le candidat. */
@WebMvcTest(controllers = EntretienController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtAuthenticationConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class EntretienControllerWebMvcTest {

	@Autowired private MockMvc mockMvc;
	@MockitoBean private EntretienService entretienService;

	private final UUID id = UUID.randomUUID();

	@Test
	void sansJetonLeCalendrierEstRefuse() throws Exception {
		mockMvc.perform(get("/api/entretiens/calendrier")).andExpect(status().isUnauthorized());
	}

	@Test
	void unCandidatNePeutPasVoirLeCalendrierDesRecruteurs() throws Exception {
		mockMvc.perform(get("/api/entretiens/calendrier").with(Jetons.role("CANDIDAT"))).andExpect(status().isForbidden());
	}

	@Test
	void unRecruteurNAPasDeRubriqueMesEntretiensCandidat() throws Exception {
		mockMvc.perform(get("/api/entretiens/moi").with(Jetons.role("RECRUTEUR"))).andExpect(status().isForbidden());
	}

	@Test
	void laRhPeutVoirLeCalendrier() throws Exception {
		mockMvc.perform(get("/api/entretiens/calendrier").with(Jetons.role("RH"))).andExpect(status().isOk());
	}

	@Test
	void unCandidatPeutVoirSesEntretiens() throws Exception {
		mockMvc.perform(get("/api/entretiens/moi").with(Jetons.role("CANDIDAT"))).andExpect(status().isOk());
	}

}
