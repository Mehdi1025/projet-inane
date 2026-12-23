package com.recrutement.onboarding;

import com.recrutement.onboarding.dto.DateArriveeRequest;
import com.recrutement.onboarding.dto.DocumentRequest;
import com.recrutement.onboarding.dto.DocumentResponse;
import com.recrutement.onboarding.dto.DossierResponse;
import com.recrutement.onboarding.dto.EtapeResponse;
import com.recrutement.onboarding.dto.EtapeStatutRequest;
import com.recrutement.onboarding.dto.MentorRequest;
import com.recrutement.onboarding.dto.ModeleEtapeRequest;
import com.recrutement.onboarding.dto.ModeleEtapeResponse;
import com.recrutement.onboarding.dto.RefusDocumentRequest;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/onboardings")
@RequiredArgsConstructor
public class OnboardingController {

	private final OnboardingService onboardingService;

	// ----- RH (tous les dossiers) et mentor (ses dossiers) -----

	@GetMapping
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public List<DossierResponse> lister() {
		return onboardingService.lister();
	}

	@PatchMapping("/etapes/{etapeId}")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public EtapeResponse changerEtape(@PathVariable UUID etapeId, @RequestBody EtapeStatutRequest request) {
		return onboardingService.changerEtape(etapeId, request.terminee());
	}

	// ----- RH uniquement -----

	@PatchMapping("/{id}/mentor")
	@PreAuthorize("hasRole('RH')")
	public DossierResponse assignerMentor(@PathVariable UUID id, @Valid @RequestBody MentorRequest request) {
		return onboardingService.assignerMentor(id, request.mentorId());
	}

	@PatchMapping("/{id}/date-arrivee")
	@PreAuthorize("hasRole('RH')")
	public DossierResponse definirDateArrivee(@PathVariable UUID id, @Valid @RequestBody DateArriveeRequest request) {
		return onboardingService.definirDateArrivee(id, request.dateArrivee());
	}

	@PostMapping("/{id}/documents")
	@PreAuthorize("hasRole('RH')")
	public DossierResponse ajouterDocument(@PathVariable UUID id, @Valid @RequestBody DocumentRequest request) {
		return onboardingService.ajouterDocument(id, request.libelle());
	}

	@PatchMapping("/documents/{documentId}/valider")
	@PreAuthorize("hasRole('RH')")
	public DocumentResponse validerDocument(@PathVariable UUID documentId) {
		return onboardingService.validerDocument(documentId);
	}

	@PatchMapping("/documents/{documentId}/refuser")
	@PreAuthorize("hasRole('RH')")
	public DocumentResponse refuserDocument(
			@PathVariable UUID documentId, @Valid @RequestBody RefusDocumentRequest request) {
		return onboardingService.refuserDocument(documentId, request.commentaire());
	}

	@PatchMapping("/{id}/terminer")
	@PreAuthorize("hasRole('RH')")
	public DossierResponse terminer(@PathVariable UUID id) {
		return onboardingService.terminer(id);
	}

	// ----- Checklist modèle (RH) -----

	@GetMapping("/modele-etapes")
	@PreAuthorize("hasRole('RH')")
	public List<ModeleEtapeResponse> listerModele() {
		return onboardingService.listerModele();
	}

	@PostMapping("/modele-etapes")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('RH')")
	public ModeleEtapeResponse ajouterModele(@Valid @RequestBody ModeleEtapeRequest request) {
		return onboardingService.ajouterModele(request);
	}

	@PutMapping("/modele-etapes/{id}")
	@PreAuthorize("hasRole('RH')")
	public ModeleEtapeResponse modifierModele(@PathVariable UUID id, @Valid @RequestBody ModeleEtapeRequest request) {
		return onboardingService.modifierModele(id, request);
	}

	@DeleteMapping("/modele-etapes/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasRole('RH')")
	public void supprimerModele(@PathVariable UUID id) {
		onboardingService.supprimerModele(id);
	}

	// ----- Nouvel employé -----

	@GetMapping("/moi")
	@PreAuthorize("hasRole('CANDIDAT')")
	public List<DossierResponse> mesDossiers() {
		return onboardingService.mesDossiers();
	}

	@PostMapping(value = "/documents/{documentId}/fichier", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@PreAuthorize("hasRole('CANDIDAT')")
	public DocumentResponse deposerDocument(
			@PathVariable UUID documentId, @RequestPart("fichier") MultipartFile fichier) {
		return onboardingService.deposerDocument(documentId, fichier);
	}

	// ----- Commun (droits vérifiés dans le service) -----

	@GetMapping("/{id}")
	public DossierResponse obtenir(@PathVariable UUID id) {
		return onboardingService.obtenir(id);
	}

	@GetMapping("/documents/{documentId}/fichier")
	public ResponseEntity<Resource> fichierDocument(@PathVariable UUID documentId) {
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"document.pdf\"")
				.body(onboardingService.fichierDocument(documentId));
	}

}
