package com.recrutement.auth;

import com.recrutement.auth.dto.AuthResponse;
import com.recrutement.auth.dto.ConnexionRequest;
import com.recrutement.auth.dto.InscriptionRequest;
import com.recrutement.auth.dto.MotDePasseOublieRequest;
import com.recrutement.auth.dto.ReinitialiserMotDePasseRequest;
import com.recrutement.utilisateur.dto.UtilisateurResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;

	@PostMapping("/inscription")
	@ResponseStatus(HttpStatus.CREATED)
	public AuthResponse inscription(@Valid @RequestBody InscriptionRequest request) {
		return authService.inscrire(request);
	}

	@PostMapping("/connexion")
	public AuthResponse connexion(@Valid @RequestBody ConnexionRequest request) {
		return authService.connecter(request);
	}

	@GetMapping("/moi")
	public UtilisateurResponse moi() {
		return authService.moi();
	}

	@PostMapping("/mot-de-passe-oublie")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void motDePasseOublie(@Valid @RequestBody MotDePasseOublieRequest request) {
		authService.motDePasseOublie(request);
	}

	@PostMapping("/reinitialiser-mot-de-passe")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void reinitialiserMotDePasse(@Valid @RequestBody ReinitialiserMotDePasseRequest request) {
		authService.reinitialiserMotDePasse(request);
	}

}