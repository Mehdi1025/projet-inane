package com.recrutement.offre;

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
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** A1 : qui a le droit d'appeler les API des offres. */
@WebMvcTest(controllers = {OffreController.class, OffrePubliqueController.class})
@Import({SecurityConfig.class, JwtConfig.class, JwtAuthenticationConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class OffreControllerWebMvcTest {

	private static final String OFFRE_VALIDE = """
			{"titre":"Dev Java","description":"Desc","lieu":"Paris","typeContrat":"CDI","competences":["Java"]}
			""";

	@Autowired private MockMvc mockMvc;
	@MockitoBean private OffreService offreService;

	@Test
	void creerUneOffreSansTokenRetourne401() throws Exception {
		mockMvc.perform(post("/api/offres").contentType(MediaType.APPLICATION_JSON).content(OFFRE_VALIDE))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void unCandidatNePeutPasCreerDOffre() throws Exception {
		mockMvc.perform(post("/api/offres").with(Jetons.role("CANDIDAT"))
						.contentType(MediaType.APPLICATION_JSON).content(OFFRE_VALIDE))
				.andExpect(status().isForbidden());
	}

	@Test
	void unRecruteurPeutCreerUneOffre() throws Exception {
		mockMvc.perform(post("/api/offres").with(Jetons.role("RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON).content(OFFRE_VALIDE))
				.andExpect(status().isCreated());
	}

	@Test
	void uneOffreSansTitreEstRefuseeAvec400() throws Exception {
		mockMvc.perform(post("/api/offres").with(Jetons.role("RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"description\":\"Desc\",\"lieu\":\"Paris\",\"typeContrat\":\"CDI\"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void leDetailDUneOffrePubliqueSeConsulteSansToken() throws Exception {
		mockMvc.perform(get("/api/offres/publiques/" + UUID.randomUUID())).andExpect(status().isOk());
	}

}
