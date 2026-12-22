package com.recrutement.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.recrutement.auth.JwtTokenService;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig(classes = {JwtConfig.class, JwtTokenService.class})
@TestPropertySource(
		properties = {
			"app.jwt.secret=test-jwt-secret-minimum-32-characters-long",
			"app.jwt.expiration-minutes=120",
		})
class JwtEncodeDecodeIntegrationTest {

	@Autowired
	private JwtTokenService jwtTokenService;

	@Autowired
	private JwtDecoder jwtDecoder;

	@Test
	void tokenGenereParLeServiceEstDecodableAvecLaMemeConfiguration() {
		UUID id = UUID.randomUUID();
		Utilisateur utilisateur = new Utilisateur();
		utilisateur.setId(id);
		utilisateur.setEmail("candidat@demo.fr");
		utilisateur.setRole(Role.CANDIDAT);

		String token = jwtTokenService.generer(utilisateur);

		Jwt jwt = jwtDecoder.decode(token);

		assertThat(jwt.getSubject()).isEqualTo(id.toString());
		assertThat(jwt.getClaimAsString("email")).isEqualTo("candidat@demo.fr");
		assertThat(jwt.getClaimAsString("role")).isEqualTo("CANDIDAT");
		assertThat(jwt.getClaimAsString("iss")).isEqualTo("recrutement-api");
	}

}