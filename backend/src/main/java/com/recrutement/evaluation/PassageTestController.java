package com.recrutement.evaluation;

import com.recrutement.evaluation.dto.CopieCandidatResponse;
import com.recrutement.evaluation.dto.EnvoiTestRequest;
import com.recrutement.evaluation.dto.PassageResponse;
import com.recrutement.evaluation.dto.SoumissionRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Envoi et passage des tests. */
@RestController
@RequestMapping("/api/passages")
@RequiredArgsConstructor
public class PassageTestController {

	private final PassageTestService passageTestService;

	// ----- Recruteur / RH -----

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public PassageResponse envoyer(@Valid @RequestBody EnvoiTestRequest request) {
		return passageTestService.envoyer(request);
	}

	@GetMapping("/candidature/{candidatureId}")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public List<PassageResponse> parCandidature(@PathVariable UUID candidatureId) {
		return passageTestService.parCandidature(candidatureId);
	}

	// ----- Candidat -----

	@GetMapping("/moi")
	@PreAuthorize("hasRole('CANDIDAT')")
	public List<PassageResponse> mesTests() {
		return passageTestService.mesTests();
	}

	@PostMapping("/{id}/demarrer")
	@PreAuthorize("hasRole('CANDIDAT')")
	public CopieCandidatResponse demarrer(@PathVariable UUID id) {
		return passageTestService.demarrer(id);
	}

	@PostMapping("/{id}/soumettre")
	@PreAuthorize("hasRole('CANDIDAT')")
	public PassageResponse soumettre(@PathVariable UUID id, @Valid @RequestBody SoumissionRequest request) {
		return passageTestService.soumettre(id, request);
	}

}
