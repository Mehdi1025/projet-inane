package com.recrutement.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtSecretValidator implements InitializingBean {

	static final int LONGUEUR_MINIMALE = 32;

	@Value("${app.jwt.secret}")
	private String jwtSecret;

	@Override
	public void afterPropertiesSet() {
		if (jwtSecret == null || jwtSecret.length() < LONGUEUR_MINIMALE) {
			throw new IllegalStateException(
					"JWT_SECRET doit contenir au moins " + LONGUEUR_MINIMALE + " caractères.");
		}
	}

}