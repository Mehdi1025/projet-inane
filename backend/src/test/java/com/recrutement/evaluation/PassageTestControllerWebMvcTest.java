package com.recrutement.evaluation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

/** A6-A7 : le candidat passe ses tests, la RH et les recruteurs les envoient et les corrigent. */
@WebMvcTest(controllers = PassageTestController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtAuthenticationConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class PassageTestControllerWebMvcTest {

	@Autowired private MockMvc mockMvc;
	@MockitoBean private PassageTestService passageTestService;
	@MockitoBean private CorrectionService correctionService;

	private final UUID id = UUID.randomUUID();

	@Test
	void sansJetonMesTestsSontRefuses() throws Exception {
		mockMvc.perform(get("/api/passages/moi")).andExpect(status().isUnauthorized());
	}

	@Test
	void unRecruteurNePeutPasDemarrerUnTestALaPlaceDuCandidat() throws Exception {
		mockMvc.perform(post("/api/passages/{id}/demarrer", id).with(Jetons.role("RECRUTEUR"))).andExpect(status().isForbidden());
	}

	@Test
	void unCandidatNePeutPasVoirLesCopiesDUneCandidature() throws Exception {
		mockMvc.perform(get("/api/passages/candidature/{id}", id).with(Jetons.role("CANDIDAT"))).andExpect(status().isForbidden());
	}

	@Test
	void unCandidatPeutVoirSesTests() throws Exception {
		mockMvc.perform(get("/api/passages/moi").with(Jetons.role("CANDIDAT"))).andExpect(status().isOk());
	}

	@Test
	void unCandidatPeutDemarrerSonTest() throws Exception {
		mockMvc.perform(post("/api/passages/{id}/demarrer", id).with(Jetons.role("CANDIDAT"))).andExpect(status().isOk());
	}

	@Test
	void unRecruteurPeutVoirLesTestsDUneCandidature() throws Exception {
		mockMvc.perform(get("/api/passages/candidature/{id}", id).with(Jetons.role("RECRUTEUR"))).andExpect(status().isOk());
	}

}
