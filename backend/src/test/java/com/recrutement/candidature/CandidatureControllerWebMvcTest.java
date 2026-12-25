package com.recrutement.candidature;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** A2 : qui a le droit d'appeler les API des candidatures. */
@WebMvcTest(controllers = CandidatureController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtAuthenticationConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class CandidatureControllerWebMvcTest {

	@Autowired private MockMvc mockMvc;
	@MockitoBean private CandidatureService candidatureService;

	private final MockMultipartFile cv = new MockMultipartFile("cv", "cv.pdf", "application/pdf", "%PDF".getBytes());

	@Test
	void unRecruteurNePeutPasPostuler() throws Exception {
		mockMvc.perform(multipart("/api/candidatures").file(cv)
						.param("offreId", UUID.randomUUID().toString())
						.param("consentementRgpd", "true")
						.with(Jetons.role("RECRUTEUR")))
				.andExpect(status().isForbidden());
	}

	@Test
	void unCandidatPeutPostuler() throws Exception {
		mockMvc.perform(multipart("/api/candidatures").file(cv)
						.param("offreId", UUID.randomUUID().toString())
						.param("consentementRgpd", "true")
						.with(Jetons.role("CANDIDAT")))
				.andExpect(status().isCreated());
	}

	@Test
	void mesCandidaturesSansTokenRetourne401() throws Exception {
		mockMvc.perform(get("/api/candidatures/moi")).andExpect(status().isUnauthorized());
	}

	@Test
	void unRecruteurNAPasDeMesCandidatures() throws Exception {
		mockMvc.perform(get("/api/candidatures/moi").with(Jetons.role("RECRUTEUR"))).andExpect(status().isForbidden());
	}

	@Test
	void unCandidatNeVoitPasLesCandidaturesDUneOffre() throws Exception {
		mockMvc.perform(get("/api/candidatures/offre/" + UUID.randomUUID()).with(Jetons.role("CANDIDAT")))
				.andExpect(status().isForbidden());
	}

}
