package com.recrutement.ia.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ia")
public record IaProperties(
		String apiKey,
		String baseUrl,
		String modele,
		int timeoutSecondes,
		int longueurMaxTexte) {
}