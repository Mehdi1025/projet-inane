package com.recrutement.auth;

import com.recrutement.auth.dto.AuthResponse;
import com.recrutement.auth.dto.ConnexionRequest;
import com.recrutement.auth.dto.InscriptionRequest;
import com.recrutement.auth.dto.MotDePasseOublieRequest;
import com.recrutement.auth.dto.ReinitialiserMotDePasseRequest;
import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import com.recrutement.utilisateur.dto.UtilisateurResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

	public static final String MESSAGE_IDENTIFIANTS_INVALIDES = "Identifiants invalides.";

	private final UtilisateurRepository utilisateurRepository;
	private final JetonReinitialisationRepository jetonReinitialisationRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtTokenService jwtTokenService;
	private final CurrentUser currentUser;

	@Value("${app.frontend-url}")
	private String frontendUrl;

	@Transactional
	public AuthResponse inscrire(InscriptionRequest request) {
		String email = normaliserEmail(request.email());
		if (utilisateurRepository.existsByEmailIgnoreCase(email)) {
			throw new ConflictException("Un compte existe déjà avec cet e-mail.");
		}
		Utilisateur utilisateur = new Utilisateur();
		utilisateur.setEmail(email);
		utilisateur.setMotDePasseHash(passwordEncoder.encode(request.motDePasse()));
		utilisateur.setPrenom(request.prenom());
		utilisateur.setNom(request.nom());
		utilisateur.setTelephone(request.telephone());
		utilisateur.setRole(Role.CANDIDAT);
		utilisateur.setActif(true);
		utilisateurRepository.save(utilisateur);
		return tokenEtProfil(utilisateur);
	}

	@Transactional(readOnly = true)
	public AuthResponse connecter(ConnexionRequest request) {
		String email = normaliserEmail(request.email());
		var utilisateurOpt = utilisateurRepository.findByEmailIgnoreCase(email);
		if (utilisateurOpt.isEmpty()) {
			throw identifiantsInvalides();
		}
		Utilisateur utilisateur = utilisateurOpt.get();
		if (!passwordEncoder.matches(request.motDePasse(), utilisateur.getMotDePasseHash())) {
			throw identifiantsInvalides();
		}
		if (!utilisateur.isActif()) {
			throw new ForbiddenActionException("Compte désactivé.");
		}
		return tokenEtProfil(utilisateur);
	}

	private static BadCredentialsException identifiantsInvalides() {
		return new BadCredentialsException(MESSAGE_IDENTIFIANTS_INVALIDES);
	}

	@Transactional(readOnly = true)
	public UtilisateurResponse moi() {
		UUID id = currentUser.id();
		Utilisateur utilisateur = utilisateurRepository
				.findById(id)
				.orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
		return UtilisateurResponse.depuis(utilisateur);
	}

	@Transactional
	public void motDePasseOublie(MotDePasseOublieRequest request) {
		String email = normaliserEmail(request.email());
		utilisateurRepository.findByEmailIgnoreCase(email).ifPresent(utilisateur -> {
			String jetonClair = UUID.randomUUID().toString();
			String jetonHash = hasher(jetonClair);

			JetonReinitialisation jeton = new JetonReinitialisation();
			jeton.setUtilisateur(utilisateur);
			jeton.setJetonHash(jetonHash);
			jeton.setExpireLe(Instant.now().plus(1, ChronoUnit.HOURS));
			jetonReinitialisationRepository.save(jeton);

			String lien = frontendUrl + "/reinitialiser-mot-de-passe?jeton=" + jetonClair;
			log.info("Réinitialisation mot de passe (dev) — utilisateur={} lien={}", email, lien);
		});
	}

	@Transactional
	public void reinitialiserMotDePasse(ReinitialiserMotDePasseRequest request) {
		String jetonHash = hasher(request.jeton());
		JetonReinitialisation jeton = jetonReinitialisationRepository
				.findByJetonHashAndUtiliseFalseAndExpireLeAfter(jetonHash, Instant.now())
				.orElseThrow(() -> new NotFoundException("Jeton invalide ou expiré."));

		Utilisateur utilisateur = jeton.getUtilisateur();
		utilisateur.setMotDePasseHash(passwordEncoder.encode(request.nouveauMotDePasse()));
		jeton.setUtilise(true);
	}

	private AuthResponse tokenEtProfil(Utilisateur utilisateur) {
		String token = jwtTokenService.generer(utilisateur);
		return new AuthResponse(token, UtilisateurResponse.depuis(utilisateur));
	}

	private static String normaliserEmail(String email) {
		return email.trim().toLowerCase();
	}

	static String hasher(String valeur) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(valeur.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash);
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 indisponible", e);
		}
	}

}