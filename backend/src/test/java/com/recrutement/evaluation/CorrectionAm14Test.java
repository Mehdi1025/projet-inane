package com.recrutement.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.offre.StatutOffre;
import com.recrutement.support.Fabrique;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CorrectionAm14Test {

    @Mock
    private PassageTestRepository passageRepository;

    @Mock
    private TestQuestionRepository testQuestionRepository;

    @Mock
    private ChoixQuestionRepository choixRepository;

    @Mock
    private ReponseRepository reponseRepository;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private CorrectionService correctionService;

    private Utilisateur recruteur;
    private PassageTest passage;
    private Question question;
    private ChoixQuestion bonneReponse1;
    private ChoixQuestion bonneReponse2;

    private final List<Reponse> reponses = new ArrayList<>();

    @BeforeEach
    void preparer() {

        recruteur = Fabrique.utilisateur(Role.RECRUTEUR);

        var offre = Fabrique.offre(
                recruteur, StatutOffre.PUBLIEE);

        var candidat = Fabrique.utilisateur(Role.CANDIDAT);

        var candidature = Fabrique.candidature(
                offre, candidat, StatutCandidature.EN_COURS);

        var test = Fabrique.test(recruteur, 20);

        passage = Fabrique.passage(
                test, candidature, StatutPassageTest.TERMINE);

        question = Fabrique.question(
                TypeQuestion.QCM, 3, recruteur);

        bonneReponse1 = Fabrique.choix(
                question, "Java", true);

        bonneReponse2 = Fabrique.choix(
                question, "Spring", true);

        var mauvaiseReponse = Fabrique.choix(
                question, "Photoshop", false);

        when(testQuestionRepository
                .findByTest_IdOrderByOrdreAsc(test.getId()))
                .thenReturn(List.of(
                        new TestQuestion(test, question, 1)));

        when(choixRepository
                .findByQuestionIdOrderByLibelleAsc(question.getId()))
                .thenReturn(List.of(
                        bonneReponse1,
                        bonneReponse2,
                        mauvaiseReponse));

        when(reponseRepository.findByPassageId(passage.getId()))
                .thenReturn(reponses);

        when(passageRepository.findById(passage.getId()))
                .thenReturn(Optional.of(passage));
    }

    private void cocher(Question q, ChoixQuestion choix) {

        Reponse reponse = new Reponse();

        reponse.setPassage(passage);
        reponse.setQuestion(q);
        reponse.setChoix(choix);

        reponses.add(reponse);
    }

    @Test
    void toutesLesBonnesReponsesDUnQcmMultipleDonnentCentPourCent() {

        cocher(question, bonneReponse1);
        cocher(question, bonneReponse2);

        correctionService.corrigerAutomatiquement(passage);

        assertThat(passage.getScoreAuto()).isEqualTo(3);
        assertThat(passage.getScoreTotal())
                .isEqualByComparingTo("100.00");

        assertThat(reponses.get(0).getPointsObtenus())
                .isEqualByComparingTo("3");

        assertThat(reponses.get(1).getPointsObtenus())
                .isEqualByComparingTo("0");
    }

    @Test
    void unQcmSansReponseDonneZeroPourCent() {

        correctionService.corrigerAutomatiquement(passage);

        assertThat(passage.getScoreAuto()).isZero();

        assertThat(passage.getScoreTotal())
                .isEqualByComparingTo("0.00");
    }

    @Test
    void uneQuestionDePersonnaliteNeModifiePasLeScore() {

        var test = passage.getTest();

        var personnalite = Fabrique.question(
                TypeQuestion.PERSONNALITE, 5, recruteur);

        var choix = Fabrique.choix(
                personnalite, "Travail en équipe", false);

        when(testQuestionRepository
                .findByTest_IdOrderByOrdreAsc(test.getId()))
                .thenReturn(List.of(
                        new TestQuestion(test, question, 1),
                        new TestQuestion(test, personnalite, 2)));

        cocher(question, bonneReponse1);
        cocher(question, bonneReponse2);
        cocher(personnalite, choix);

        correctionService.corrigerAutomatiquement(passage);

        assertThat(passage.getScoreAuto()).isEqualTo(3);

        assertThat(passage.getScoreTotal())
                .isEqualByComparingTo("100.00");

        assertThat(reponses.get(2).getPointsObtenus())
                .isNull();
    }

    @Test
    void unAutreRecruteurNePeutPasConsulterLaCopie() {

        when(currentUser.role()).thenReturn("RECRUTEUR");
        when(currentUser.id()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() ->
                correctionService.obtenirCopie(passage.getId()))
                .isInstanceOf(ForbiddenActionException.class);
    }
}