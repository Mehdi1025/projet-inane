package com.recrutement.offre;

import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.offre.dto.OffreRequest;
import com.recrutement.offre.dto.OffreResponse;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class OffreService {

	private final OffreRepository offreRepository;
	private final UtilisateurRepository utilisateurRepository;
	private final CurrentUser currentUser;

	// ----- Back-office (RH et recruteur) -----

	public OffreResponse creer(OffreRequest request) {
		verifierSalaires(request);
		Utilisateur recruteur = utilisateurRepository.findById(currentUser.id())
				.orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
		Offre offre = new Offre();
		appliquer(offre, request);
		offre.setStatut(StatutOffre.BROUILLON);
		offre.setRecruteur(recruteur);
		return OffreResponse.depuis(offreRepository.save(offre));
	}

	@Transactional(readOnly = true)
	public List<OffreResponse> listerMesOffres() {
		List<Offre> offres = estRh()
				? offreRepository.findAllByOrderByCreatedAtDesc()
				: offreRepository.findByRecruteurIdOrderByCreatedAtDesc(currentUser.id());
		return offres.stream().map(OffreResponse::depuis).toList();
	}

	@Transactional(readOnly = true)
	public OffreResponse obtenir(UUID id) {
		return OffreResponse.depuis(chargerOffreAutorisee(id));
	}

	public OffreResponse modifier(UUID id, OffreRequest request) {
		verifierSalaires(request);
		Offre offre = chargerOffreAutorisee(id);
		if (offre.getStatut() == StatutOffre.CLOTUREE || offre.getStatut() == StatutOffre.ARCHIVEE) {
			throw new ConflictException("Une offre clôturée ou archivée ne peut plus être modifiée.");
		}
		appliquer(offre, request);
		return OffreResponse.depuis(offre);
	}

	public OffreResponse publier(UUID id) {
		Offre offre = chargerOffreAutorisee(id);
		if (offre.getStatut() != StatutOffre.BROUILLON) {
			throw new ConflictException("Seule une offre en brouillon peut être publiée.");
		}
		offre.setStatut(StatutOffre.PUBLIEE);
		offre.setPublieeLe(Instant.now());
		return OffreResponse.depuis(offre);
	}

	public OffreResponse cloturer(UUID id) {
		Offre offre = chargerOffreAutorisee(id);
		if (offre.getStatut() != StatutOffre.PUBLIEE) {
			throw new ConflictException("Seule une offre publiée peut être clôturée.");
		}
		offre.setStatut(StatutOffre.CLOTUREE);
		return OffreResponse.depuis(offre);
	}

	public void supprimer(UUID id) {
		Offre offre = chargerOffreAutorisee(id);
		if (offre.getStatut() != StatutOffre.BROUILLON) {
			throw new ConflictException(
					"Seule une offre en brouillon peut être supprimée. Clôturez-la plutôt.");
		}
		offreRepository.delete(offre);
	}

	// ----- Partie publique (candidats et visiteurs) -----

	@Transactional(readOnly = true)
	public Page<OffreResponse> rechercherPubliques(
			String lieu, TypeContrat typeContrat, String motCle, Pageable pageable) {
		Specification<Offre> spec = OffreSpecifications.statut(StatutOffre.PUBLIEE);
		for (Specification<Offre> filtre : Arrays.asList(
				OffreSpecifications.lieu(lieu),
				OffreSpecifications.typeContrat(typeContrat),
				OffreSpecifications.motCle(motCle))) {
			if (filtre != null) {
				spec = spec.and(filtre);
			}
		}
		return offreRepository.findAll(spec, pageable).map(OffreResponse::depuis);
	}

	@Transactional(readOnly = true)
	public OffreResponse obtenirPublique(UUID id) {
		Offre offre = offreRepository.findById(id)
				.filter(o -> o.getStatut() == StatutOffre.PUBLIEE)
				.orElseThrow(() -> new NotFoundException("Offre introuvable."));
		return OffreResponse.depuis(offre);
	}

	// ----- Outils internes -----

	/** RH : toutes les offres. Recruteur : uniquement les siennes. */
	private Offre chargerOffreAutorisee(UUID id) {
		Offre offre = offreRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Offre introuvable."));
		if (!estRh() && !offre.getRecruteur().getId().equals(currentUser.id())) {
			throw new ForbiddenActionException("Cette offre appartient à un autre recruteur.");
		}
		return offre;
	}

	private boolean estRh() {
		return Role.RH.name().equals(currentUser.role());
	}

	private void verifierSalaires(OffreRequest request) {
		if (request.salaireMin() != null && request.salaireMax() != null
				&& request.salaireMin().compareTo(request.salaireMax()) > 0) {
			throw new ConflictException("Le salaire minimum doit être inférieur au salaire maximum.");
		}
	}

	private void appliquer(Offre offre, OffreRequest request) {
		offre.setTitre(request.titre().trim());
		offre.setDescription(request.description().trim());
		offre.setLieu(request.lieu().trim());
		offre.setTypeContrat(request.typeContrat());
		offre.setSalaireMin(request.salaireMin());
		offre.setSalaireMax(request.salaireMax());
		offre.setCompetences(request.competences() == null ? new ArrayList<>() : new ArrayList<>(request.competences()));
	}

}
