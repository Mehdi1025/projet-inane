package com.recrutement.onboarding;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.FichierInvalideException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.onboarding.dto.DocumentResponse;
import com.recrutement.onboarding.dto.DossierResponse;
import com.recrutement.onboarding.dto.EtapeResponse;
import com.recrutement.onboarding.dto.ModeleEtapeRequest;
import com.recrutement.onboarding.dto.ModeleEtapeResponse;
import com.recrutement.stockage.FileStorageService;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class OnboardingService {

	private final DossierOnboardingRepository dossierRepository;
	private final EtapeOnboardingRepository etapeRepository;
	private final DocumentOnboardingRepository documentRepository;
	private final ModeleEtapeOnboardingRepository modeleRepository;
	private final CandidatureRepository candidatureRepository;
	private final UtilisateurRepository utilisateurRepository;
	private final FileStorageService fileStorageService;
	private final CurrentUser currentUser;

	// ----- Création automatique (appelée par OnboardingCreationListener) -----

	public void creerDossier(UUID candidatureId) {
		if (dossierRepository.existsByCandidatureId(candidatureId)) {
			return;
		}
		Candidature candidature = candidatureRepository.findById(candidatureId)
				.orElseThrow(() -> new NotFoundException("Candidature introuvable."));
		Utilisateur employe = candidature.getCandidat();
		employe.setOnboardingActif(true);

		DossierOnboarding dossier = new DossierOnboarding();
		dossier.setCandidature(candidature);
		dossier.setEmploye(employe);
		dossier.setStatut(StatutDossierOnboarding.EN_COURS);
		dossier = dossierRepository.save(dossier);

		// Copie de la checklist modèle dans le dossier.
		for (ModeleEtapeOnboarding modele : modeleRepository.findAllByOrderByOrdreAsc()) {
			EtapeOnboarding etape = new EtapeOnboarding();
			etape.setDossier(dossier);
			etape.setOrdre(modele.getOrdre());
			etape.setLibelle(modele.getLibelle());
			etape.setDescription(modele.getDescription());
			etapeRepository.save(etape);
		}
		// Documents à fournir.
		for (String libelle : ContenuOnboardingParDefaut.DOCUMENTS) {
			ajouterDocumentInterne(dossier, libelle);
		}
	}

	// ----- Lecture -----

	@Transactional(readOnly = true)
	public List<DossierResponse> lister() {
		List<DossierOnboarding> dossiers = estRh()
				? dossierRepository.findAllByOrderByCreatedAtDesc()
				: dossierRepository.findByMentorIdOrderByCreatedAtDesc(currentUser.id());
		return dossiers.stream().map(this::reponse).toList();
	}

	@Transactional(readOnly = true)
	public List<DossierResponse> mesDossiers() {
		return dossierRepository.findByEmployeIdOrderByCreatedAtDesc(currentUser.id()).stream()
				.map(this::reponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public DossierResponse obtenir(UUID id) {
		DossierOnboarding dossier = charger(id);
		verifierLecture(dossier);
		return reponse(dossier);
	}

	// ----- RH : réglages du dossier -----

	public DossierResponse assignerMentor(UUID id, UUID mentorId) {
		DossierOnboarding dossier = chargerModifiable(id);
		Utilisateur mentor = utilisateurRepository.findById(mentorId)
				.orElseThrow(() -> new NotFoundException("Mentor introuvable."));
		if (mentor.getRole() == Role.CANDIDAT || !mentor.isActif()) {
			throw new ConflictException("Le mentor doit être un recruteur ou un RH actif.");
		}
		dossier.setMentor(mentor);
		return reponse(dossier);
	}

	public DossierResponse definirDateArrivee(UUID id, LocalDate date) {
		DossierOnboarding dossier = chargerModifiable(id);
		dossier.setDateArrivee(date);
		return reponse(dossier);
	}

	public DossierResponse ajouterDocument(UUID id, String libelle) {
		DossierOnboarding dossier = chargerModifiable(id);
		ajouterDocumentInterne(dossier, libelle.trim());
		return reponse(dossier);
	}

	public DossierResponse terminer(UUID id) {
		DossierOnboarding dossier = chargerModifiable(id);
		boolean etapesFinies = etapeRepository.findByDossierIdOrderByOrdreAsc(id).stream()
				.allMatch(EtapeOnboarding::isTerminee);
		boolean documentsValides = documentRepository.findByDossierIdOrderByLibelleAsc(id).stream()
				.allMatch(d -> d.getStatut() == StatutDocumentOnboarding.VALIDE);
		if (!etapesFinies || !documentsValides) {
			throw new ConflictException("Toutes les étapes et tous les documents doivent être terminés et validés.");
		}
		dossier.setStatut(StatutDossierOnboarding.TERMINE);
		return reponse(dossier);
	}

	// ----- Documents -----

	/** L'employé dépose le PDF d'un document demandé. */
	public DocumentResponse deposerDocument(UUID documentId, MultipartFile fichier) {
		DocumentOnboarding document = chargerDocument(documentId);
		DossierOnboarding dossier = document.getDossier();
		if (!dossier.getEmploye().getId().equals(currentUser.id())) {
			throw new ForbiddenActionException("Ce document ne vous concerne pas.");
		}
		verifierEnCours(dossier);
		if (document.getStatut() == StatutDocumentOnboarding.VALIDE) {
			throw new ConflictException("Ce document est déjà validé.");
		}
		if (fichier == null || fichier.isEmpty()) {
			throw new FichierInvalideException("Le fichier PDF est obligatoire.");
		}
		try (InputStream contenu = fichier.getInputStream()) {
			document.setFichierChemin(fileStorageService.enregistrerPdf("onboarding", contenu, fichier.getSize()));
		}
		catch (IOException ex) {
			throw new FichierInvalideException("Lecture du fichier impossible.");
		}
		document.setStatut(StatutDocumentOnboarding.DEPOSE);
		document.setDeposeLe(Instant.now());
		document.setCommentaireRh(null);
		return DocumentResponse.depuis(document);
	}

	public DocumentResponse validerDocument(UUID documentId) {
		DocumentOnboarding document = chargerDocumentPourRh(documentId);
		document.setStatut(StatutDocumentOnboarding.VALIDE);
		document.setValidePar(utilisateurConnecte());
		document.setValideLe(Instant.now());
		document.setCommentaireRh(null);
		return DocumentResponse.depuis(document);
	}

	public DocumentResponse refuserDocument(UUID documentId, String commentaire) {
		DocumentOnboarding document = chargerDocumentPourRh(documentId);
		document.setStatut(StatutDocumentOnboarding.REFUSE);
		document.setCommentaireRh(commentaire.trim());
		document.setValidePar(utilisateurConnecte());
		document.setValideLe(Instant.now());
		return DocumentResponse.depuis(document);
	}

	@Transactional(readOnly = true)
	public Resource fichierDocument(UUID documentId) {
		DocumentOnboarding document = chargerDocument(documentId);
		verifierLecture(document.getDossier());
		if (document.getFichierChemin() == null) {
			throw new NotFoundException("Aucun fichier déposé pour ce document.");
		}
		return fileStorageService.lire(document.getFichierChemin());
	}

	// ----- Étapes (checklist) -----

	/** RH ou mentor cochent / décochent une étape. */
	public EtapeResponse changerEtape(UUID etapeId, boolean terminee) {
		EtapeOnboarding etape = etapeRepository.findById(etapeId)
				.orElseThrow(() -> new NotFoundException("Étape introuvable."));
		DossierOnboarding dossier = etape.getDossier();
		verifierRhOuMentor(dossier);
		verifierEnCours(dossier);
		etape.setTerminee(terminee);
		etape.setTermineeLe(terminee ? Instant.now() : null);
		return EtapeResponse.depuis(etape);
	}

	// ----- Checklist modèle (RH) -----

	@Transactional(readOnly = true)
	public List<ModeleEtapeResponse> listerModele() {
		return modeleRepository.findAllByOrderByOrdreAsc().stream().map(ModeleEtapeResponse::depuis).toList();
	}

	public ModeleEtapeResponse ajouterModele(ModeleEtapeRequest request) {
		if (modeleRepository.existsByOrdre(request.ordre())) {
			throw new ConflictException("Une étape modèle existe déjà avec l'ordre " + request.ordre() + ".");
		}
		ModeleEtapeOnboarding modele = new ModeleEtapeOnboarding();
		appliquerModele(modele, request);
		return ModeleEtapeResponse.depuis(modeleRepository.save(modele));
	}

	public ModeleEtapeResponse modifierModele(UUID id, ModeleEtapeRequest request) {
		ModeleEtapeOnboarding modele = modeleRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Étape modèle introuvable."));
		if (modele.getOrdre() != request.ordre() && modeleRepository.existsByOrdre(request.ordre())) {
			throw new ConflictException("Une étape modèle existe déjà avec l'ordre " + request.ordre() + ".");
		}
		appliquerModele(modele, request);
		return ModeleEtapeResponse.depuis(modele);
	}

	public void supprimerModele(UUID id) {
		modeleRepository.delete(modeleRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Étape modèle introuvable.")));
	}

	// ----- Outils internes -----

	private DossierOnboarding charger(UUID id) {
		return dossierRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Dossier d'onboarding introuvable."));
	}

	private DossierOnboarding chargerModifiable(UUID id) {
		DossierOnboarding dossier = charger(id);
		verifierEnCours(dossier);
		return dossier;
	}

	private DocumentOnboarding chargerDocument(UUID id) {
		return documentRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Document introuvable."));
	}

	private DocumentOnboarding chargerDocumentPourRh(UUID id) {
		DocumentOnboarding document = chargerDocument(id);
		verifierEnCours(document.getDossier());
		if (document.getStatut() != StatutDocumentOnboarding.DEPOSE) {
			throw new ConflictException("Seul un document déposé peut être validé ou refusé.");
		}
		return document;
	}

	private void ajouterDocumentInterne(DossierOnboarding dossier, String libelle) {
		DocumentOnboarding document = new DocumentOnboarding();
		document.setDossier(dossier);
		document.setLibelle(libelle);
		document.setStatut(StatutDocumentOnboarding.A_FOURNIR);
		documentRepository.save(document);
	}

	private void appliquerModele(ModeleEtapeOnboarding modele, ModeleEtapeRequest request) {
		modele.setOrdre(request.ordre());
		modele.setLibelle(request.libelle().trim());
		modele.setDescription(request.description() == null || request.description().isBlank()
				? null : request.description().trim());
	}

	private Utilisateur utilisateurConnecte() {
		return utilisateurRepository.findById(currentUser.id())
				.orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
	}

	private boolean estRh() {
		return Role.RH.name().equals(currentUser.role());
	}

	private boolean estMentor(DossierOnboarding dossier) {
		return dossier.getMentor() != null && dossier.getMentor().getId().equals(currentUser.id());
	}

	private void verifierEnCours(DossierOnboarding dossier) {
		if (dossier.getStatut() == StatutDossierOnboarding.TERMINE) {
			throw new ConflictException("Ce dossier d'onboarding est terminé.");
		}
	}

	private void verifierRhOuMentor(DossierOnboarding dossier) {
		if (!estRh() && !estMentor(dossier)) {
			throw new ForbiddenActionException("Réservé à la RH et au mentor de ce dossier.");
		}
	}

	/** RH : tout. Mentor : ses dossiers. Employé : le sien. */
	private void verifierLecture(DossierOnboarding dossier) {
		if (estRh() || estMentor(dossier) || dossier.getEmploye().getId().equals(currentUser.id())) {
			return;
		}
		throw new ForbiddenActionException("Vous n'avez pas accès à ce dossier.");
	}

	private DossierResponse reponse(DossierOnboarding dossier) {
		List<EtapeResponse> etapes = etapeRepository.findByDossierIdOrderByOrdreAsc(dossier.getId()).stream()
				.map(EtapeResponse::depuis)
				.toList();
		List<DocumentResponse> documents = documentRepository.findByDossierIdOrderByLibelleAsc(dossier.getId()).stream()
				.map(DocumentResponse::depuis)
				.toList();
		return DossierResponse.depuis(dossier, etapes, documents);
	}

}
