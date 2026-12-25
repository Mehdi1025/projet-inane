package com.recrutement.statistique;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.recrutement.common.exception.GlobalExceptionHandler;
import com.recrutement.config.JwtAuthenticationConfig;
import com.recrutement.config.JwtConfig;
import com.recrutement.config.SecurityConfig;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** A8 : les statistiques sont réservées à la RH et aux recruteurs. */
@WebMvcTest(controllers = StatistiqueController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtAuthenticationConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class StatistiqueControllerWebMvcTest {

	@Autowired private MockMvc mockMvc;
	@MockitoBean private StatistiqueService statistiqueService;

	private static RequestPostProcessor jeton(String role) {
		return jwt()
				.jwt(j -> j.subject(UUID.randomUUID().toString())
						.claim("email", role.toLowerCase() + "@test.fr")
						.claim("role", role))
				.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	@Test
	void sansJetonLesStatistiquesSontRefusees() throws Exception {
		mockMvc.perform(get("/api/statistiques")).andExpect(status().isUnauthorized());
	}

	@Test
	void unCandidatNePeutPasVoirLesStatistiques() throws Exception {
		mockMvc.perform(get("/api/statistiques").with(jeton("CANDIDAT"))).andExpect(status().isForbidden());
	}

	@Test
	void laRhPeutVoirLeTableauDeBord() throws Exception {
		mockMvc.perform(get("/api/statistiques").with(jeton("RH"))).andExpect(status().isOk());
	}

	@Test
	void unRecruteurPeutVoirLEvolution() throws Exception {
		mockMvc.perform(get("/api/statistiques/evolution").param("mois", "3").with(jeton("RECRUTEUR")))
				.andExpect(status().isOk());
	}

}
