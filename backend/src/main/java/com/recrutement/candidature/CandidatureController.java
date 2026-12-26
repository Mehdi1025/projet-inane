package com.recrutement.candidature;

import com.recrutement.candidature.dto.CandidatureResponse;
import com.recrutement.candidature.dto.ChangerStatutRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/candidatures")
@RequiredArgsConstructor
public class CandidatureController {

	private final CandidatureService candidatureService;

	// ----- Candidat -----

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('CANDIDAT')")
	public CandidatureResponse deposer(
			@RequestParam UUID offreId,
			@RequestPart("cv") MultipartFile cv,
			@RequestParam(required = false) String lettreTexte,
			@RequestPart(value = "lettre", required = false) MultipartFile lettre,
			@RequestParam boolean consentementRgpd) {
		return candidatureService.deposer(offreId, cv, lettreTexte, lettre, consentementRgpd);
	}

	@GetMapping("/moi")
	@PreAuthorize("hasRole('CANDIDAT')")
	public List<CandidatureResponse> mesCandidatures() {
		return candidatureService.mesCandidatures();
	}

	@PatchMapping("/{id}/retirer")
	@PreAuthorize("hasRole('CANDIDAT')")
	public CandidatureResponse retirer(@PathVariable UUID id) {
		return candidatureService.retirer(id);
	}

	// ----- Recruteur / RH -----

	@GetMapping("/offre/{offreId}")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public List<CandidatureResponse> listerParOffre(@PathVariable UUID offreId) {
		return candidatureService.listerParOffre(offreId);
	}

	@PatchMapping("/{id}/statut")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public CandidatureResponse changerStatut(
			@PathVariable UUID id, @Valid @RequestBody ChangerStatutRequest request) {
		return candidatureService.changerStatut(id, request.statut());
	}

	@PostMapping("/{id}/score/recalculer")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public CandidatureResponse recalculerScore(@PathVariable UUID id) {
		return candidatureService.recalculerScore(id);
	}

	// ----- Commun (droits vérifiés dans le service) -----

	@GetMapping("/{id}")
	public CandidatureResponse obtenir(@PathVariable UUID id) {
		return candidatureService.obtenir(id);
	}

	@GetMapping("/{id}/cv")
	public ResponseEntity<Resource> cv(@PathVariable UUID id) {
		return pdf(candidatureService.cv(id), "cv.pdf");
	}

	@GetMapping("/{id}/lettre")
	public ResponseEntity<Resource> lettre(@PathVariable UUID id) {
		return pdf(candidatureService.lettre(id), "lettre.pdf");
	}

	private static ResponseEntity<Resource> pdf(Resource fichier, String nom) {
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + nom + "\"")
				.body(fichier);
	}

}
