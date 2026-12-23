package com.recrutement.entretien;

import com.recrutement.candidature.Candidature;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.entretien.dto.CommentaireResponse;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Commentaires internes des recruteurs / RH (jamais visibles par le candidat). */
@Service
@RequiredArgsConstructor
@Transactional
public class CommentaireService {

	private final CommentaireRepository commentaireRepository;
	private final UtilisateurRepository utilisateurRepository;
	private final AccesCandidature acces;
	private final CurrentUser currentUser;

	public CommentaireResponse ajouter(UUID candidatureId, String contenu) {
		Candidature candidature = acces.charger(candidatureId);
		acces.verifierGestionnaire(candidature);
		Utilisateur auteur = utilisateurRepository.findById(currentUser.id())
				.orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));

		Commentaire commentaire = new Commentaire();
		commentaire.setCandidature(candidature);
		commentaire.setAuteur(auteur);
		// On garde l'étape à laquelle le commentaire a été écrit (reçue, en cours, entretien…).
		commentaire.setStatutCandidature(candidature.getStatut());
		commentaire.setContenu(contenu.trim());
		return CommentaireResponse.depuis(commentaireRepository.save(commentaire));
	}

	@Transactional(readOnly = true)
	public List<CommentaireResponse> lister(UUID candidatureId) {
		acces.verifierGestionnaire(acces.charger(candidatureId));
		return commentaireRepository.findByCandidatureIdOrderByCreatedAtAsc(candidatureId).stream()
				.map(CommentaireResponse::depuis)
				.toList();
	}

}
