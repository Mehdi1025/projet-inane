package com.recrutement.evaluation;

import com.recrutement.evaluation.dto.CopieCandidatResponse;
import com.recrutement.evaluation.dto.CopieCorrigeeResponse;
import com.recrutement.evaluation.dto.CorrectionRequest;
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
import org.springframework.web.bind.annotation.PatchMapping;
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
	private final CorrectionService correctionService;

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

	/** A7 : copie complète (réponses, bonnes réponses, points) pour l'écran de correction. */
	@GetMapping("/{id}/copie")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public CopieCorrigeeResponse copie(@PathVariable UUID id) {
		return correctionService.obtenirCopie(id);
	}

	/** A7 : notes des questions ouvertes ; le score total est recalculé. */
	@PatchMapping("/{id}/correction")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public CopieCorrigeeResponse corriger(@PathVariable UUID id, @Valid @RequestBody CorrectionRequest request) {
		return correctionService.corrigerManuellement(id, request);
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
