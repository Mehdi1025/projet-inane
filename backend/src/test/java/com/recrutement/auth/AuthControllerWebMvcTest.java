package com.recrutement.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.recrutement.auth.dto.ConnexionRequest;
import com.recrutement.auth.dto.InscriptionRequest;
import com.recrutement.auth.dto.MotDePasseOublieRequest;
import com.recrutement.common.exception.GlobalExceptionHandler;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.config.JwtAuthenticationConfig;
import com.recrutement.config.JwtConfig;
import com.recrutement.config.SecurityConfig;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AuthController.class)
@Import({
	SecurityConfig.class,
	JwtConfig.class,
	JwtAuthenticationConfig.class,
	AuthService.class,
	CurrentUser.class,
	GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class AuthControllerWebMvcTest {

	@Autowired
	private MockMvc mockMvc;

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Autowired
	private PasswordEncoder passwordEncoder;

	@MockitoBean
	private UtilisateurRepository utilisateurRepository;

	@MockitoBean
	private JetonReinitialisationRepository jetonReinitialisationRepository;

	@MockitoBean
	private JwtTokenService jwtTokenService;

	@Test
	void inscriptionCreeUnCandidat() throws Exception {
		when(jwtTokenService.generer(any(Utilisateur.class))).thenReturn("jeton-test");
		when(utilisateurRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
		when(utilisateurRepository.save(any(Utilisateur.class))).thenAnswer(invocation -> {
			Utilisateur utilisateur = invocation.getArgument(0);
			utilisateur.setId(UUID.randomUUID());
			return utilisateur;
		});

		var body = new InscriptionRequest(
				"nouveau@candidat.fr", "motdepasseSolide", "Nina", "Nom", null);

		mockMvc.perform(post("/api/auth/inscription")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(body)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.utilisateur.email").value("nouveau@candidat.fr"))
				.andExpect(jsonPath("$.utilisateur.role").value("CANDIDAT"));
	}

	@Test
	void compteDesactive401SiMauvaisMotDePasseEt403SiMotDePasseCorrect() throws Exception {
		Utilisateur inactif = new Utilisateur();
		inactif.setId(UUID.randomUUID());
		inactif.setEmail("inactif@demo.fr");
		inactif.setMotDePasseHash(passwordEncoder.encode("bonMotDePasse"));
		inactif.setActif(false);
		inactif.setRole(Role.CANDIDAT);

		when(utilisateurRepository.findByEmailIgnoreCase("inactif@demo.fr")).thenReturn(Optional.of(inactif));

		mockMvc.perform(post("/api/auth/connexion")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new ConnexionRequest("inactif@demo.fr", "mauvais"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
				.andExpect(jsonPath("$.message").value(AuthService.MESSAGE_IDENTIFIANTS_INVALIDES));

		mockMvc.perform(post("/api/auth/connexion")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new ConnexionRequest("inactif@demo.fr", "bonMotDePasse"))))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"))
				.andExpect(jsonPath("$.message").value("Compte désactivé."));
	}

	@Test
	void connexionRetourneUnToken() throws Exception {
		when(jwtTokenService.generer(any(Utilisateur.class))).thenReturn("jeton-test");
		UUID id = UUID.randomUUID();
		Utilisateur utilisateur = new Utilisateur();
		utilisateur.setId(id);
		utilisateur.setEmail("candidat@demo.fr");
		utilisateur.setMotDePasseHash(passwordEncoder.encode("secretDemo12"));
		utilisateur.setPrenom("Camille");
		utilisateur.setNom("Candidat");
		utilisateur.setRole(Role.CANDIDAT);
		utilisateur.setActif(true);

		when(utilisateurRepository.findByEmailIgnoreCase("candidat@demo.fr")).thenReturn(Optional.of(utilisateur));

		var body = new ConnexionRequest("candidat@demo.fr", "secretDemo12");

		mockMvc.perform(post("/api/auth/connexion")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(body)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.utilisateur.id").value(id.toString()));
	}

	@Test
	void connexionEmailInconnuEtMauvaisMotDePasseMemeReponse() throws Exception {
		UUID id = UUID.randomUUID();
		Utilisateur utilisateur = new Utilisateur();
		utilisateur.setId(id);
		utilisateur.setEmail("existant@demo.fr");
		utilisateur.setMotDePasseHash(passwordEncoder.encode("bonMotDePasse"));
		utilisateur.setActif(true);
		utilisateur.setRole(Role.CANDIDAT);

		when(utilisateurRepository.findByEmailIgnoreCase("inconnu@demo.fr")).thenReturn(Optional.empty());
		when(utilisateurRepository.findByEmailIgnoreCase("existant@demo.fr")).thenReturn(Optional.of(utilisateur));

		MvcResult inconnu = mockMvc.perform(post("/api/auth/connexion")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new ConnexionRequest("inconnu@demo.fr", "nimporte"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
				.andExpect(jsonPath("$.message").value(AuthService.MESSAGE_IDENTIFIANTS_INVALIDES))
				.andReturn();

		MvcResult mauvaisMotDePasse = mockMvc.perform(post("/api/auth/connexion")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new ConnexionRequest("existant@demo.fr", "mauvais"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
				.andExpect(jsonPath("$.message").value(AuthService.MESSAGE_IDENTIFIANTS_INVALIDES))
				.andReturn();

		var reponseInconnue = objectMapper.readTree(inconnu.getResponse().getContentAsString());
		var reponseMauvais = objectMapper.readTree(mauvaisMotDePasse.getResponse().getContentAsString());
		org.assertj.core.api.Assertions.assertThat(reponseMauvais.get("code").asText())
				.isEqualTo(reponseInconnue.get("code").asText());
		org.assertj.core.api.Assertions.assertThat(reponseMauvais.get("message").asText())
				.isEqualTo(reponseInconnue.get("message").asText());
	}

	@Test
	void motDePasseOublieRetourne200MemeSiEmailInconnu() throws Exception {
		when(utilisateurRepository.findByEmailIgnoreCase("inconnu@demo.fr")).thenReturn(Optional.empty());

		mockMvc.perform(post("/api/auth/mot-de-passe-oublie")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new MotDePasseOublieRequest("inconnu@demo.fr"))))
				.andExpect(status().isOk());

		verify(jetonReinitialisationRepository, never()).save(any());
	}

	@Test
	void motDePasseOublieRetourne200SiEmailConnu() throws Exception {
		Utilisateur utilisateur = new Utilisateur();
		utilisateur.setId(UUID.randomUUID());
		utilisateur.setEmail("connu@demo.fr");
		when(utilisateurRepository.findByEmailIgnoreCase("connu@demo.fr")).thenReturn(Optional.of(utilisateur));
		when(jetonReinitialisationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

		mockMvc.perform(post("/api/auth/mot-de-passe-oublie")
						.contentType(APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new MotDePasseOublieRequest("connu@demo.fr"))))
				.andExpect(status().isOk());

		verify(jetonReinitialisationRepository).save(any());
	}

	@Test
	void moiAvecTokenRetourneLeProfil() throws Exception {
		UUID id = UUID.randomUUID();
		Utilisateur utilisateur = new Utilisateur();
		utilisateur.setId(id);
		utilisateur.setEmail("rh@demo.fr");
		utilisateur.setPrenom("Alex");
		utilisateur.setNom("RH");
		utilisateur.setRole(Role.RH);
		utilisateur.setActif(true);

		when(utilisateurRepository.findById(id)).thenReturn(Optional.of(utilisateur));

		mockMvc.perform(get("/api/auth/moi")
						.with(jwt()
								.jwt(j -> j.subject(id.toString())
										.claim("email", "rh@demo.fr")
										.claim("role", "RH"))
								.authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority(
										"ROLE_RH"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("rh@demo.fr"))
				.andExpect(jsonPath("$.role").value("RH"));
	}

}