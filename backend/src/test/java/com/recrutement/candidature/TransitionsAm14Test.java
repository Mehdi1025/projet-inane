package com.recrutement.candidature;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.recrutement.common.event.CandidatureStatutChangeEvent;
import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.ia.ScoreCorrespondanceRepository;
import com.recrutement.ia.ScoreMotsClesService;
import com.recrutement.offre.OffreRepository;
import com.recrutement.offre.StatutOffre;
import com.recrutement.stockage.FileStorageService;
import com.recrutement.support.Fabrique;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.UtilisateurRepository;

import java.util.Optional;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class TransitionsAm14Test {

    @Mock
    private CandidatureRepository candidatureRepository;

    @Mock
    private OffreRepository offreRepository;

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private CurrentUser currentUser;

    @Mock
    private ScoreCorrespondanceRepository scoreCorrespondanceRepository;

    @Mock
    private ScoreMotsClesService scoreMotsClesService;

    @InjectMocks
    private CandidatureService candidatureService;

    private Candidature preparer(StatutCandidature statut) {

        var recruteur = Fabrique.utilisateur(Role.RECRUTEUR);
        var candidat = Fabrique.utilisateur(Role.CANDIDAT);

        var offre = Fabrique.offre(
                recruteur, StatutOffre.PUBLIEE);

        var candidature = Fabrique.candidature(
                offre, candidat, statut);

        when(currentUser.role()).thenReturn("RECRUTEUR");
        when(currentUser.id()).thenReturn(recruteur.getId());

        when(candidatureRepository.findById(candidature.getId()))
                .thenReturn(Optional.of(candidature));

        return candidature;
    }

    @ParameterizedTest
    @CsvSource({
            "RECUE, REJETEE",
            "EN_COURS, ENTRETIEN",
            "EN_COURS, ACCEPTEE",
            "EN_COURS, REJETEE",
            "ENTRETIEN, ACCEPTEE",
            "ENTRETIEN, REJETEE"
    })
    void lesTransitionsAutoriseesSontAcceptees(
            StatutCandidature ancien,
            StatutCandidature nouveau) {

        Candidature candidature = preparer(ancien);

        var resultat = candidatureService.changerStatut(
                candidature.getId(), nouveau);

        assertThat(resultat.statut()).isEqualTo(nouveau);

        assertThat(candidature.getStatut()).isEqualTo(nouveau);

        verify(eventPublisher)
                .publishEvent(any(CandidatureStatutChangeEvent.class));
    }

    @ParameterizedTest
    @CsvSource({
            "RECUE, ACCEPTEE",
            "RECUE, ENTRETIEN",
            "RECUE, RETIREE",
            "EN_COURS, RECUE",
            "ENTRETIEN, EN_COURS",
            "ACCEPTEE, REJETEE",
            "REJETEE, EN_COURS",
            "RETIREE, ACCEPTEE",
            "EN_COURS, EN_COURS"
    })
    void lesTransitionsInterditesSontRefusees(
            StatutCandidature ancien,
            StatutCandidature nouveau) {

        Candidature candidature = preparer(ancien);

        assertThatThrownBy(() ->
                candidatureService.changerStatut(
                        candidature.getId(), nouveau))
                .isInstanceOf(ConflictException.class);

        assertThat(candidature.getStatut()).isEqualTo(ancien);

        verifyNoInteractions(eventPublisher);
    }
}