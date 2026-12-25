package com.recrutement.offre;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.exception.NotFoundException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.offre.dto.OffreRequest;
import com.recrutement.support.Fabrique;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/** A1 : règles du cycle de vie des offres. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OffreServiceTest {

	@Mock private OffreRepository offreRepository;
	@Mock private UtilisateurRepository utilisateurRepository;
	@Mock private CurrentUser currentUser;
	@InjectMocks private OffreService offreService;

	private Utilisateur recruteur;

	@BeforeEach
	void connecterRecruteur() {
		recruteur = Fabrique.utilisateur(Role.RECRUTEUR);
		when(currentUser.id()).thenReturn(recruteur.getId());
		when(currentUser.role()).thenReturn("RECRUTEUR");
	}

	private static OffreRequest requete(Integer min, Integer max) {
		return new OffreRequest("Développeur Java", "Description", "Paris", TypeContrat.CDI,
				min == null ? null : BigDecimal.valueOf(min), max == null ? null : BigDecimal.valueOf(max), List.of("Java"));
	}

	@Test
	void creerMetEnBrouillonEtAttribueAuRecruteurConnecte() {
		when(utilisateurRepository.findById(recruteur.getId())).thenReturn(Optional.of(recruteur));
		when(offreRepository.save(any(Offre.class))).thenAnswer(i -> i.getArgument(0));

		var reponse = offreService.creer(requete(35000, 42000));

		assertThat(reponse.statut()).isEqualTo(StatutOffre.BROUILLON);
		assertThat(reponse.recruteurId()).isEqualTo(recruteur.getId());
	}

	@Test
	void salaireMinSuperieurAuMaxEstRefuse() {
		assertThatThrownBy(() -> offreService.creer(requete(50000, 30000))).isInstanceOf(ConflictException.class);
		verify(offreRepository, never()).save(any());
	}

	@Test
	void publierUnBrouillonLeRendPublicAvecSaDate() {
		Offre offre = Fabrique.offre(recruteur, StatutOffre.BROUILLON);
		when(offreRepository.findById(offre.getId())).thenReturn(Optional.of(offre));

		var reponse = offreService.publier(offre.getId());

		assertThat(reponse.statut()).isEqualTo(StatutOffre.PUBLIEE);
		assertThat(reponse.publieeLe()).isNotNull();
	}

	@Test
	void publierUneOffreDejaPublieeEstRefuse() {
		Offre offre = Fabrique.offre(recruteur, StatutOffre.PUBLIEE);
		when(offreRepository.findById(offre.getId())).thenReturn(Optional.of(offre));

		assertThatThrownBy(() -> offreService.publier(offre.getId())).isInstanceOf(ConflictException.class);
	}

	@Test
	void cloturerUnBrouillonEstRefuse() {
		Offre offre = Fabrique.offre(recruteur, StatutOffre.BROUILLON);
		when(offreRepository.findById(offre.getId())).thenReturn(Optional.of(offre));

		assertThatThrownBy(() -> offreService.cloturer(offre.getId())).isInstanceOf(ConflictException.class);
	}

	@Test
	void supprimerUneOffrePublieeEstRefuse() {
		Offre offre = Fabrique.offre(recruteur, StatutOffre.PUBLIEE);
		when(offreRepository.findById(offre.getId())).thenReturn(Optional.of(offre));

		assertThatThrownBy(() -> offreService.supprimer(offre.getId())).isInstanceOf(ConflictException.class);
		verify(offreRepository, never()).delete(any(Offre.class));
	}

	@Test
	void unRecruteurNePeutPasModifierLOffreDUnCollegue() {
		Offre offre = Fabrique.offre(Fabrique.utilisateur(Role.RECRUTEUR), StatutOffre.BROUILLON);
		when(offreRepository.findById(offre.getId())).thenReturn(Optional.of(offre));

		assertThatThrownBy(() -> offreService.modifier(offre.getId(), requete(null, null)))
				.isInstanceOf(ForbiddenActionException.class);
	}

	@Test
	void laRhPeutModifierLOffreDeNImporteQuelRecruteur() {
		when(currentUser.role()).thenReturn("RH");
		Offre offre = Fabrique.offre(Fabrique.utilisateur(Role.RECRUTEUR), StatutOffre.BROUILLON);
		when(offreRepository.findById(offre.getId())).thenReturn(Optional.of(offre));

		var reponse = offreService.modifier(offre.getId(), requete(30000, 40000));

		assertThat(reponse.salaireMax()).isEqualByComparingTo("40000");
	}

	@Test
	void unBrouillonNEstPasVisibleCotePublic() {
		Offre offre = Fabrique.offre(recruteur, StatutOffre.BROUILLON);
		when(offreRepository.findById(offre.getId())).thenReturn(Optional.of(offre));

		assertThatThrownBy(() -> offreService.obtenirPublique(offre.getId())).isInstanceOf(NotFoundException.class);
	}

}
