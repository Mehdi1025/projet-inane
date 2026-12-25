package com.recrutement.support;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import java.util.UUID;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Faux jetons JWT pour les tests de controllers (même principe que les tests de Mahdi). */
public final class Jetons {

	private Jetons() {
	}

	public static RequestPostProcessor role(String role) {
		return jwt()
				.jwt(j -> j.subject(UUID.randomUUID().toString())
						.claim("email", role.toLowerCase() + "@demo.fr")
						.claim("role", role))
				.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

}
