package com.recrutement.candidature;

import com.recrutement.candidature.dto.CandidatureResponse;
import com.recrutement.candidature.dto.ScoreCvResponse;
import com.recrutement.ia.ScoreCorrespondance;
import com.recrutement.ia.ScoreCorrespondanceRepository;
import com.recrutement.ia.ScoreMotsClesService;
import com.recrutement.common.event.CandidatureDeposeeEvent;
import com.recrutement.common.event.CandidatureStatutChangeEvent;
import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.FichierInvalideException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.offre.Offre;
import com.recrutement.offre.OffreRepository;
import com.recrutement.offre.StatutOffre;
import com.recrutement.stockage.FileStorageService;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class CandidatureService {

	/** Transitions autorisées pour le recruteur / la RH. */
	private static final Map<StatutCandidature, Set<StatutCandidature>> TRANSITIONS = Map.of(
			StatutCandidature.RECUE, EnumSet.of(StatutCandidature.EN_COURS, StatutCandidature.REJETEE),
			StatutCandidature.EN_COURS, EnumSet.of(
					StatutCandidature.ENTRETIEN, StatutCandidature.ACCEPTEE, StatutCandidature.REJETEE),
			StatutCandidature.ENTRETIEN, EnumSet.of(StatutCandidature.ACCEPTEE, StatutCandidature.REJETEE));

	private static final Set<StatutCandidature> STATUTS_FINAUX =
			EnumSet.of(StatutCandidature.ACCEPTEE, StatutCandidature.REJETEE, StatutCandidature.RETIREE);

	private final CandidatureRepository candidatureRepository;
	private final OffreRepository offreRepository;
	private final UtilisateurRepository utilisateurRepository;
	private final FileStorageService fileStorageService;
	private final ApplicationEventPublisher eventPublisher;
	private final CurrentUser currentUser;
	private final ScoreCorrespondanceRepository scoreCorrespondanceRepository;
	private final ScoreMotsClesService scoreMotsClesService;

	// ----- Candidat -----

	public CandidatureResponse deposer(
			UUID offreId, MultipartFile cv, String lettreTexte, MultipartFile lettre, boolean consentementRgpd) {
		if (!consentementRgpd) {
			throw new ConflictException("Le consentement RGPD est obligatoire pour postuler.");
		}
		if (cv == null || cv.isEmpty()) {
			throw new FichierInvalideException("Le CV (PDF) est obligatoire.");
		}
		Offre offre = offreRepository.findById(offreId)
				.filter(o -> o.getStatut() == StatutOffre.PUBLIEE)
				.orElseThrow(() -> new NotFoundException("Offre introuvable ou non publiée."));
		UUID candidatId = currentUser.id();
		if (candidatureRepository.existsByOffreIdAndCandidatId(offreId, candidatId)) {
			throw new ConflictException("Vous avez déjà postulé à cette offre.");
		}
		Utilisateur candidat = utilisateurRepository.findById(candidatId)
				.orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));

		Candidature candidature = new Candidature();
		candidature.setOffre(offre);
		candidature.setCandidat(candidat);
		candidature.setCvChemin(enregistrer("cv", cv));
		if (lettre != null && !lettre.isEmpty()) {
			candidature.setLettreChemin(enregistrer("lettres", lettre));
		}
		candidature.setLettreTexte(lettreTexte == null || lettreTexte.isBlank() ? null : lettreTexte.trim());
		candidature.setStatut(StatutCandidature.RECUE);
		candidature.setConsentementRgpd(true);
		candidature.setConsentementLe(Instant.now());
		candidature = candidatureRepository.save(candidature);

		// Déclenche la notification du recruteur (M6) et, plus tard, l'analyse du CV (M7).
		eventPublisher.publishEvent(new CandidatureDeposeeEvent(candidature.getId()));
		return CandidatureResponse.depuis(candidature);
	}

	@Transactional(readOnly = true)
	public List<CandidatureResponse> mesCandidatures() {
		return candidatureRepository.findByCandidatIdOrderByCreatedAtDesc(currentUser.id()).stream()
				.map(CandidatureResponse::depuis)
				.toList();
	}

	public CandidatureResponse retirer(UUID id) {
		Candidature candidature = charger(id);
		if (!candidature.getCandidat().getId().equals(currentUser.id())) {
			throw new ForbiddenActionException("Cette candidature ne vous appartient pas.");
		}
		if (STATUTS_FINAUX.contains(candidature.getStatut())) {
			throw new ConflictException("Cette candidature ne peut plus être retirée.");
		}
		return changer(candidature, StatutCandidature.RETIREE);
	}

	// ----- Recruteur / RH -----

	@Transactional(readOnly = true)
	public List<CandidatureResponse> listerParOffre(UUID offreId) {
		Offre offre = offreRepository.findById(offreId)
				.orElseThrow(() -> new NotFoundException("Offre introuvable."));
		verifierGestionnaire(offre);
		Map<UUID, ScoreCorrespondance> scoresParCandidature =
				scoreCorrespondanceRepository.findByCandidature_Offre_Id(offreId).stream()
						.collect(
								Collectors.toMap(
										s -> s.getCandidature().getId(), Function.identity()));
		return candidatureRepository.findByOffreIdOrderByCreatedAtDesc(offreId).stream()
				.map(
						c -> {
							ScoreCvResponse scoreCv =
									scoreCvDepuis(scoresParCandidature.get(c.getId()));
							return CandidatureResponse.avecScores(
									c,
									candidatureRepository.scoreMoyenTests(c.getId()),
									scoreCv);
						})
				.toList();
	}

	public CandidatureResponse recalculerScore(UUID id) {
		Candidature candidature = charger(id);
		verifierGestionnaire(candidature.getOffre());
		scoreMotsClesService.recalculer(id);
		return obtenir(id);
	}

	public CandidatureResponse changerStatut(UUID id, StatutCandidature nouveau) {
		Candidature candidature = charger(id);
		verifierGestionnaire(candidature.getOffre());
		Set<StatutCandidature> possibles = TRANSITIONS.getOrDefault(candidature.getStatut(), Set.of());
		if (!possibles.contains(nouveau)) {
			throw new ConflictException(
					"Passage de " + candidature.getStatut() + " à " + nouveau + " non autorisé.");
		}
		return changer(candidature, nouveau);
	}

	// ----- Commun -----

	@Transactional(readOnly = true)
	public CandidatureResponse obtenir(UUID id) {
		Candidature candidature = charger(id);
		verifierLecture(candidature);
		// Le score des tests est réservé au recruteur et à la RH (A7).
		if (Role.CANDIDAT.name().equals(currentUser.role())) {
			return CandidatureResponse.depuis(candidature);
		}
		ScoreCvResponse scoreCv =
				scoreCorrespondanceRepository
						.findByCandidature_Id(id)
						.map(ScoreCvResponse::depuis)
						.orElse(null);
		return CandidatureResponse.avecScores(
				candidature, candidatureRepository.scoreMoyenTests(id), scoreCv);
	}

	@Transactional(readOnly = true)
	public Resource cv(UUID id) {
		Candidature candidature = charger(id);
		verifierLecture(candidature);
		return fileStorageService.lire(candidature.getCvChemin());
	}

	@Transactional(readOnly = true)
	public Resource lettre(UUID id) {
		Candidature candidature = charger(id);
		verifierLecture(candidature);
		if (candidature.getLettreChemin() == null) {
			throw new NotFoundException("Aucune lettre PDF pour cette candidature.");
		}
		return fileStorageService.lire(candidature.getLettreChemin());
	}

	// ----- Outils internes -----

	private CandidatureResponse changer(Candidature candidature, StatutCandidature nouveau) {
		StatutCandidature ancien = candidature.getStatut();
		candidature.setStatut(nouveau);
		// Déclenche les e-mails « acceptée » / « refusée » (M6) et, plus tard, l'onboarding (A4).
		eventPublisher.publishEvent(new CandidatureStatutChangeEvent(candidature.getId(), ancien, nouveau));
		return CandidatureResponse.depuis(candidature);
	}

	private static ScoreCvResponse scoreCvDepuis(ScoreCorrespondance score) {
		return score != null ? ScoreCvResponse.depuis(score) : null;
	}

	private Candidature charger(UUID id) {
		return candidatureRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Candidature introuvable."));
	}

	/** RH : tout. Recruteur : seulement les candidatures de ses offres. */
	private void verifierGestionnaire(Offre offre) {
		if (Role.RH.name().equals(currentUser.role())) {
			return;
		}
		if (!offre.getRecruteur().getId().equals(currentUser.id())) {
			throw new ForbiddenActionException("Cette offre appartient à un autre recruteur.");
		}
	}

	/** Le candidat voit la sienne ; RH et recruteur de l'offre voient tout. */
	private void verifierLecture(Candidature candidature) {
		if (Role.CANDIDAT.name().equals(currentUser.role())) {
			if (!candidature.getCandidat().getId().equals(currentUser.id())) {
				throw new ForbiddenActionException("Cette candidature ne vous appartient pas.");
			}
			return;
		}
		verifierGestionnaire(candidature.getOffre());
	}

	private String enregistrer(String categorie, MultipartFile fichier) {
		try (InputStream contenu = fichier.getInputStream()) {
			return fileStorageService.enregistrerPdf(categorie, contenu, fichier.getSize());
		}
		catch (IOException ex) {
			throw new FichierInvalideException("Lecture du fichier impossible.");
		}
	}

}
