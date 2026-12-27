package com.recrutement.ia.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recrutement.ia.config.IaProperties;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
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
	private static final int DELAI_RETRY_429_DEFAUT_SECONDES = 10;

	private static final Semaphore APPELS_LLM = new Semaphore(1, true);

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
		try {
			APPELS_LLM.acquire();
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IaIndisponibleException("Appel au fournisseur IA interrompu.", ex);
		}
		try {
			return executerAvecRetry429(corps, url, modele);
		}
		finally {
			APPELS_LLM.release();
		}
	}

	private String executerAvecRetry429(Map<String, Object> corps, String url, String modele) {
		RestClientResponseException derniere429 = null;
		for (int tentative = 0; tentative < 2; tentative++) {
			if (tentative > 0) {
				pauseAvantRetry429(derniere429);
			}
			long debutMs = System.nanoTime();
			log.debug("Appel LLM url={} modele={}", url, modele);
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
				if (http == 429 && tentative == 0) {
					derniere429 = ex;
					continue;
				}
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
				throw new IaIndisponibleException(
						"Délai dépassé lors de l'appel au fournisseur IA.", ex);
			}
		}
		throw new IaIndisponibleException(
				"Erreur du fournisseur IA (HTTP 429).", derniere429);
	}

	private static void pauseAvantRetry429(RestClientResponseException ex429) {
		long secondes = DELAI_RETRY_429_DEFAUT_SECONDES;
		if (ex429 != null) {
			List<String> entetes = ex429.getResponseHeaders().get(HttpHeaders.RETRY_AFTER);
			if (entetes != null && !entetes.isEmpty()) {
				try {
					secondes = Math.max(0, Long.parseLong(entetes.getFirst().trim()));
				}
				catch (NumberFormatException ignore) {
					// garde le délai par défaut
				}
			}
		}
		try {
			TimeUnit.SECONDS.sleep(secondes);
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IaIndisponibleException("Attente avant nouvel essai IA interrompue.", ex);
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