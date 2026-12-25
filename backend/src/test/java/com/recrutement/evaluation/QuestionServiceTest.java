package com.recrutement.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.recrutement.common.exception.ConflictException;
import com.recrutement.common.exception.ForbiddenActionException;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.evaluation.dto.ChoixRequest;
import com.recrutement.evaluation.dto.QuestionRequest;
import com.recrutement.support.Fabrique;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/** A5 : cohérence des questions de la banque. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class QuestionServiceTest {

	@Mock private QuestionRepository questionRepository;
	@Mock private ChoixQuestionRepository choixRepository;
	@Mock private TestQuestionRepository testQuestionRepository;
	@Mock private ReponseRepository reponseRepository;
	@Mock private UtilisateurRepository utilisateurRepository;
	@Mock private CurrentUser currentUser;
	@InjectMocks private QuestionService questionService;

	private Utilisateur recruteur;

	@BeforeEach
	void preparer() {
		recruteur = Fabrique.utilisateur(Role.RECRUTEUR);
		when(currentUser.id()).thenReturn(recruteur.getId());
		when(currentUser.role()).thenReturn("RECRUTEUR");
		when(utilisateurRepository.findById(recruteur.getId())).thenReturn(Optional.of(recruteur));
		when(questionRepository.save(any(Question.class))).thenAnswer(i -> i.getArgument(0));
	}

	@Test
	void unQcmSansBonneReponseEstRefuse() {
		var requete = new QuestionRequest(TypeQuestion.QCM, "Question ?", 1,
				List.of(new ChoixRequest("A", false), new ChoixRequest("B", false)));

		assertThatThrownBy(() -> questionService.creer(requete)).isInstanceOf(ConflictException.class);
		verify(questionRepository, never()).save(any());
	}

	@Test
	void unQcmAvecUnSeulChoixEstRefuse() {
		var requete = new QuestionRequest(TypeQuestion.QCM, "Question ?", 1, List.of(new ChoixRequest("A", true)));

		assertThatThrownBy(() -> questionService.creer(requete)).isInstanceOf(ConflictException.class);
	}

	@Test
	void uneQuestionOuverteAvecDesChoixEstRefusee() {
		var requete = new QuestionRequest(TypeQuestion.OUVERTE, "Expliquez…", 5, List.of(new ChoixRequest("A", false)));

		assertThatThrownBy(() -> questionService.creer(requete)).isInstanceOf(ConflictException.class);
	}

	@Test
	void uneQuestionDePersonnaliteNeGardeAucuneBonneReponse() {
		var requete = new QuestionRequest(TypeQuestion.PERSONNALITE, "Vous êtes plutôt…", 0,
				List.of(new ChoixRequest("Calme", true), new ChoixRequest("Énergique", false)));

		questionService.creer(requete);

		ArgumentCaptor<ChoixQuestion> captor = ArgumentCaptor.forClass(ChoixQuestion.class);
		verify(choixRepository, times(2)).save(captor.capture());
		assertThat(captor.getAllValues()).noneMatch(ChoixQuestion::isCorrect);
	}

	@Test
	void modifierUneQuestionDejaRepondueEstRefuse() {
		Question q = Fabrique.question(TypeQuestion.OUVERTE, 5, recruteur);
		when(questionRepository.findById(q.getId())).thenReturn(Optional.of(q));
		when(reponseRepository.existsByQuestionId(q.getId())).thenReturn(true);

		assertThatThrownBy(() -> questionService.modifier(q.getId(),
				new QuestionRequest(TypeQuestion.OUVERTE, "Nouveau", 5, List.of())))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void supprimerUneQuestionUtiliseeDansUnTestEstRefuse() {
		Question q = Fabrique.question(TypeQuestion.OUVERTE, 5, recruteur);
		when(questionRepository.findById(q.getId())).thenReturn(Optional.of(q));
		when(testQuestionRepository.existsByQuestion_Id(q.getId())).thenReturn(true);

		assertThatThrownBy(() -> questionService.supprimer(q.getId())).isInstanceOf(ConflictException.class);
		verify(questionRepository, never()).delete(any());
	}

	@Test
	void unRecruteurNePeutPasModifierLaQuestionDUnAutre() {
		Question q = Fabrique.question(TypeQuestion.OUVERTE, 5, Fabrique.utilisateur(Role.RECRUTEUR));
		when(questionRepository.findById(q.getId())).thenReturn(Optional.of(q));

		assertThatThrownBy(() -> questionService.supprimer(q.getId())).isInstanceOf(ForbiddenActionException.class);
	}

}
