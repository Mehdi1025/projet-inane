package com.recrutement.entretien;

import com.recrutement.entretien.dto.EntretienRequest;
import com.recrutement.entretien.dto.EntretienResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/entretiens")
@RequiredArgsConstructor
public class EntretienController {

	private final EntretienService entretienService;

	// ----- Recruteur / RH -----

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public EntretienResponse planifier(@Valid @RequestBody EntretienRequest request) {
		return entretienService.planifier(request);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public EntretienResponse modifier(@PathVariable UUID id, @Valid @RequestBody EntretienRequest request) {
		return entretienService.modifier(id, request);
	}

	@PatchMapping("/{id}/annuler")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public EntretienResponse annuler(@PathVariable UUID id) {
		return entretienService.annuler(id);
	}

	@PatchMapping("/{id}/terminer")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public EntretienResponse terminer(@PathVariable UUID id) {
		return entretienService.terminer(id);
	}

	/** Pour le calendrier. Dates ISO, ex. 2027-01-01T00:00:00Z (facultatives). */
	@GetMapping("/calendrier")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public List<EntretienResponse> calendrier(
			@RequestParam(required = false) Instant du, @RequestParam(required = false) Instant au) {
		return entretienService.calendrier(du, au);
	}

	// ----- Candidat -----

	@GetMapping("/moi")
	@PreAuthorize("hasRole('CANDIDAT')")
	public List<EntretienResponse> mesEntretiens() {
		return entretienService.mesEntretiens();
	}

	// ----- Commun (droits vérifiés dans le service) -----

	@GetMapping("/candidature/{candidatureId}")
	public List<EntretienResponse> parCandidature(@PathVariable UUID candidatureId) {
		return entretienService.parCandidature(candidatureId);
	}

	@GetMapping("/{id}")
	public EntretienResponse obtenir(@PathVariable UUID id) {
		return entretienService.obtenir(id);
	}

}
