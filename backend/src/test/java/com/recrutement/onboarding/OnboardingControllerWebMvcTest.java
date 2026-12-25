package com.recrutement.onboarding;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

/** A4 : gestion des dossiers par la RH, suivi par le mentor, consultation par l'employé. */
@WebMvcTest(controllers = OnboardingController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtAuthenticationConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class OnboardingControllerWebMvcTest {

	@Autowired private MockMvc mockMvc;
	@MockitoBean private OnboardingService onboardingService;

	private final UUID id = UUID.randomUUID();

	@Test
	void sansJetonLesDossiersSontRefuses() throws Exception {
		mockMvc.perform(get("/api/onboardings")).andExpect(status().isUnauthorized());
	}

	@Test
	void unCandidatNePeutPasVoirTousLesDossiers() throws Exception {
		mockMvc.perform(get("/api/onboardings").with(Jetons.role("CANDIDAT"))).andExpect(status().isForbidden());
	}

	@Test
	void unRecruteurNePeutPasModifierLaChecklistModele() throws Exception {
		mockMvc.perform(get("/api/onboardings/modele-etapes").with(Jetons.role("RECRUTEUR"))).andExpect(status().isForbidden());
	}

	@Test
	void unRecruteurNePeutPasCloturerUnDossier() throws Exception {
		mockMvc.perform(patch("/api/onboardings/{id}/terminer", id).with(Jetons.role("RECRUTEUR"))).andExpect(status().isForbidden());
	}

	@Test
	void laRhPeutVoirLaChecklistModele() throws Exception {
		mockMvc.perform(get("/api/onboardings/modele-etapes").with(Jetons.role("RH"))).andExpect(status().isOk());
	}

	@Test
	void unCandidatPeutVoirSonDossier() throws Exception {
		mockMvc.perform(get("/api/onboardings/moi").with(Jetons.role("CANDIDAT"))).andExpect(status().isOk());
	}

}
