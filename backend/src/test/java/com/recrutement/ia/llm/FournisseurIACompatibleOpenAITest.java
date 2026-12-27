package com.recrutement.ia.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.recrutement.ia.config.IaProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class FournisseurIACompatibleOpenAITest {

	private static final String BASE = "https://api.example.com";

	private MockRestServiceServer serveur;
	private FournisseurIACompatibleOpenAI fournisseur;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		serveur = MockRestServiceServer.bindTo(builder).build();
		IaProperties proprietes = new IaProperties("cle-test", BASE, "modele-test", 5, 12000);
		fournisseur = new FournisseurIACompatibleOpenAI(proprietes, builder);
	}

	@AfterEach
	void verifierRequetes() {
		serveur.verify();
	}

	@Test
	void estInactifSansCleApi() {
		RestClient.Builder builder = RestClient.builder();
		IaProperties sansCle = new IaProperties("", BASE, "modele-test", 5, 12000);
		FournisseurIACompatibleOpenAI inactif = new FournisseurIACompatibleOpenAI(sansCle, builder);

		assertThat(inactif.estActif()).isFalse();
		assertThatThrownBy(() -> inactif.completerJson("sys", "user"))
				.isInstanceOf(IaIndisponibleException.class)
				.hasMessageContaining("Clé IA absente");
	}

	@Test
	void completerJsonRetourneLeContenuDuPremierChoix() {
		String corpsReponse =
				"""
				{"choices":[{"message":{"content":"{\\"competences\\":[\\"Java\\"]}"}}]}
				""";
		serveur
				.expect(requestTo(BASE + "/chat/completions"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header("Authorization", "Bearer cle-test"))
				.andRespond(withSuccess(corpsReponse, MediaType.APPLICATION_JSON));

		String contenu = fournisseur.completerJson("prompt systeme", "prompt utilisateur");

		assertThat(contenu).contains("competences");
	}

	@Test
	void envoieAuthorizationModeleEtResponseFormat() {
		String corpsReponse =
				"""
				{"choices":[{"message":{"content":"{}"}}]}
				""";
		serveur
				.expect(requestTo(BASE + "/chat/completions"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header("Authorization", "Bearer cle-test"))
				.andExpect(
						content()
								.json(
										"""
										{
										  "model": "modele-test",
										  "response_format": { "type": "json_object" }
										}
										""",
										false))
				.andRespond(withSuccess(corpsReponse, MediaType.APPLICATION_JSON));

		fournisseur.completerJson("sys", "user");
	}

	@Test
	void retryUneFoisApres429PuisSucces() {
		String corpsReponse =
				"""
				{"choices":[{"message":{"content":"{}"}}]}
				""";
		serveur
				.expect(requestTo(BASE + "/chat/completions"))
				.andRespond(requete -> reponse429AvecRetryAfter("0"));
		serveur
				.expect(requestTo(BASE + "/chat/completions"))
				.andRespond(withSuccess(corpsReponse, MediaType.APPLICATION_JSON));

		String contenu = fournisseur.completerJson("sys", "user");

		assertThat(contenu).isEqualTo("{}");
	}

	@Test
	void deuxErreurs429ProvoquentIaIndisponible() {
		serveur
				.expect(requestTo(BASE + "/chat/completions"))
				.andRespond(requete -> reponse429AvecRetryAfter("0"));
		serveur
				.expect(requestTo(BASE + "/chat/completions"))
				.andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

		assertThatThrownBy(() -> fournisseur.completerJson("sys", "user"))
				.isInstanceOf(IaIndisponibleException.class)
				.hasMessageContaining("HTTP 429");
	}

	private static MockClientHttpResponse reponse429AvecRetryAfter(String retryAfter) {
		MockClientHttpResponse reponse =
				new MockClientHttpResponse(new byte[0], HttpStatus.TOO_MANY_REQUESTS);
		reponse.getHeaders().add(HttpHeaders.RETRY_AFTER, retryAfter);
		return reponse;
	}

	@Test
	void erreurHttpProvoqueIaIndisponible() {
		serveur
				.expect(requestTo(BASE + "/chat/completions"))
				.andRespond(withBadRequest());

		assertThatThrownBy(() -> fournisseur.completerJson("sys", "user"))
				.isInstanceOf(IaIndisponibleException.class)
				.hasMessageContaining("HTTP");
	}
}