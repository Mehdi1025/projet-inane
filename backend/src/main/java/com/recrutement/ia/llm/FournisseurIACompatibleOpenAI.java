package com.recrutement.ia.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recrutement.ia.config.IaProperties;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
public class FournisseurIACompatibleOpenAI implements FournisseurIA {

	private static final String CHEMIN_COMPLETIONS = "/chat/completions";

	private final IaProperties proprietes;
	private final RestClient client;
	private final ObjectMapper objectMapper = new ObjectMapper();

	@Autowired
	public FournisseurIACompatibleOpenAI(IaProperties proprietes) {
		this(proprietes, builderAvecTimeouts(proprietes));
	}

	private static RestClient.Builder builderAvecTimeouts(IaProperties proprietes) {
		SimpleClientHttpRequestFactory usine = new SimpleClientHttpRequestFactory();
		Duration delai = Duration.ofSeconds(proprietes.timeoutSecondes());
		usine.setConnectTimeout(delai);
		usine.setReadTimeout(delai);
		return RestClient.builder().requestFactory(usine);
	}

	/** Réservé aux tests ({@code MockRestServiceServer.bindTo(builder)} puis passage du même builder). */
	FournisseurIACompatibleOpenAI(IaProperties proprietes, RestClient.Builder builder) {
		this.proprietes = proprietes;
		this.client =
				builder.baseUrl(proprietes.baseUrl())
						.defaultHeader(
								HttpHeaders.AUTHORIZATION, "Bearer " + proprietes.apiKey())
						.build();
	}

	@Override
	public boolean estActif() {
		return proprietes.apiKey() != null && !proprietes.apiKey().isBlank();
	}

	@Override
	public String completerJson(String promptSysteme, String promptUtilisateur) {
		if (!estActif()) {
			throw new IaIndisponibleException("Clé IA absente.");
		}
		Map<String, Object> corps =
				Map.of(
						"model",
						proprietes.modele(),
						"temperature",
						0,
						"response_format",
						Map.of("type", "json_object"),
						"messages",
						List.of(
								Map.of("role", "system", "content", promptSysteme),
								Map.of("role", "user", "content", promptUtilisateur)));

		String url = proprietes.baseUrl() + CHEMIN_COMPLETIONS;
		String modele = proprietes.modele();
		log.debug("Appel LLM url={} modele={}", url, modele);
		long debutMs = System.nanoTime();
		try {
			String json =
					client.post()
							.uri(CHEMIN_COMPLETIONS)
							.body(corps)
							.retrieve()
							.body(String.class);
			long dureeMs = (System.nanoTime() - debutMs) / 1_000_000L;
			log.debug(
					"Reponse LLM url={} modele={} http=200 dureeMs={}",
					url,
					modele,
					dureeMs);
			return extraireContenu(json);
		}
		catch (RestClientResponseException ex) {
			long dureeMs = (System.nanoTime() - debutMs) / 1_000_000L;
			int http = ex.getStatusCode().value();
			log.debug(
					"Reponse LLM url={} modele={} http={} dureeMs={}",
					url,
					modele,
					http,
					dureeMs);
			throw new IaIndisponibleException(
					"Erreur du fournisseur IA (HTTP " + http + ").", ex);
		}
		catch (ResourceAccessException ex) {
			long dureeMs = (System.nanoTime() - debutMs) / 1_000_000L;
			log.debug(
					"Reponse LLM url={} modele={} http=timeout dureeMs={}",
					url,
					modele,
					dureeMs);
			throw new IaIndisponibleException("Délai dépassé lors de l'appel au fournisseur IA.", ex);
		}
	}

	private String extraireContenu(String json) {
		if (json == null || json.isBlank()) {
			throw new IaIndisponibleException("Réponse vide du fournisseur IA.");
		}
		try {
			JsonNode racine = objectMapper.readTree(json);
			JsonNode choices = racine.path("choices");
			if (!choices.isArray() || choices.isEmpty()) {
				throw new IaIndisponibleException("Réponse du fournisseur IA sans choix.");
			}
			String contenu = choices.get(0).path("message").path("content").asText(null);
			if (contenu == null || contenu.isBlank()) {
				throw new IaIndisponibleException("Réponse du fournisseur IA sans contenu.");
			}
			return contenu;
		}
		catch (IaIndisponibleException ex) {
			throw ex;
		}
		catch (Exception ex) {
			throw new IaIndisponibleException("Impossible de lire la réponse du fournisseur IA.", ex);
		}
	}
}