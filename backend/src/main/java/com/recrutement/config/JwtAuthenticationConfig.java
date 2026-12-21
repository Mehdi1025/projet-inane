package com.recrutement.config;

import java.util.Collection;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

@Configuration
public class JwtAuthenticationConfig {

	@Bean
	JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(this::autoritesDepuisJwt);
		return converter;
	}

	private Collection<GrantedAuthority> autoritesDepuisJwt(org.springframework.security.oauth2.jwt.Jwt jwt) {
		String role = jwt.getClaimAsString("role");
		if (role == null || role.isBlank()) {
			return List.of();
		}
		return List.of(new SimpleGrantedAuthority("ROLE_" + role));
	}

}