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

/** A3 : les commentaires internes sont réservés à la RH et aux recruteurs. */
@WebMvcTest(controllers = CommentaireController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtAuthenticationConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class CommentaireControllerWebMvcTest {

	@Autowired private MockMvc mockMvc;
	@MockitoBean private CommentaireService commentaireService;

	private final UUID id = UUID.randomUUID();

	@Test
	void sansJetonLesCommentairesSontRefuses() throws Exception {
		mockMvc.perform(get("/api/candidatures/{id}/commentaires", id)).andExpect(status().isUnauthorized());
	}

	@Test
	void unCandidatNePeutPasLireLesCommentairesInternes() throws Exception {
		mockMvc.perform(get("/api/candidatures/{id}/commentaires", id).with(Jetons.role("CANDIDAT"))).andExpect(status().isForbidden());
	}

	@Test
	void unRecruteurPeutLireLesCommentaires() throws Exception {
		mockMvc.perform(get("/api/candidatures/{id}/commentaires", id).with(Jetons.role("RECRUTEUR"))).andExpect(status().isOk());
	}

}
