package com.recrutement.utilisateur;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.recrutement.common.exception.GlobalExceptionHandler;
import com.recrutement.config.JwtAuthenticationConfig;
import com.recrutement.config.JwtConfig;
import com.recrutement.config.SecurityConfig;
import java.util.UUID;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = UtilisateurController.class)
@Import({
	SecurityConfig.class,
	JwtConfig.class,
	JwtAuthenticationConfig.class,
	UtilisateurService.class,
	GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class UtilisateurControllerWebMvcTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private UtilisateurRepository utilisateurRepository;

	@Test
	void listeSansTokenRetourne401() throws Exception {
		mockMvc.perform(get("/api/utilisateurs")).andExpect(status().isUnauthorized());
	}

	@Test
	void listeAvecRoleCandidatRetourne403() throws Exception {
		mockMvc.perform(get("/api/utilisateurs")
						.with(jwt()
								.jwt(j -> j.subject(UUID.randomUUID().toString())
										.claim("email", "candidat@demo.fr")
										.claim("role", "CANDIDAT"))
								.authorities(new SimpleGrantedAuthority("ROLE_CANDIDAT"))))
				.andExpect(status().isForbidden());
	}

	@Test
	void listeAvecRoleRhRetourne200() throws Exception {
		mockMvc.perform(get("/api/utilisateurs")
						.with(jwt()
								.jwt(j -> j.subject(UUID.randomUUID().toString())
										.claim("email", "rh@demo.fr")
										.claim("role", "RH"))
								.authorities(new SimpleGrantedAuthority("ROLE_RH"))))
				.andExpect(status().isOk());
	}

}