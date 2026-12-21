package com.recrutement.utilisateur;

import com.recrutement.utilisateur.dto.ActivationRequest;
import com.recrutement.utilisateur.dto.ChangerRoleRequest;
import com.recrutement.utilisateur.dto.CreerUtilisateurRequest;
import com.recrutement.utilisateur.dto.UtilisateurResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/utilisateurs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('RH')")
public class UtilisateurController {

	private final UtilisateurService utilisateurService;

	@GetMapping
	public List<UtilisateurResponse> lister() {
		return utilisateurService.lister();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public UtilisateurResponse creer(@Valid @RequestBody CreerUtilisateurRequest request) {
		return utilisateurService.creer(request);
	}

	@PatchMapping("/{id}/role")
	public UtilisateurResponse changerRole(
			@PathVariable UUID id, @Valid @RequestBody ChangerRoleRequest request) {
		return utilisateurService.changerRole(id, request);
	}

	@PatchMapping("/{id}/activation")
	public UtilisateurResponse changerActivation(
			@PathVariable UUID id, @Valid @RequestBody ActivationRequest request) {
		return utilisateurService.changerActivation(id, request);
	}

}