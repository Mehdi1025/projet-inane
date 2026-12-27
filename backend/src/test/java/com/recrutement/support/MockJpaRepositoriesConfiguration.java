package com.recrutement.support;

import static org.mockito.Mockito.mock;

import com.recrutement.auth.JetonReinitialisationRepository;
import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.entretien.CommentaireRepository;
import com.recrutement.entretien.EntretienParticipantRepository;
import com.recrutement.entretien.EntretienRepository;
import com.recrutement.evaluation.ChoixQuestionRepository;
import com.recrutement.evaluation.EvaluationTestRepository;
import com.recrutement.evaluation.PassageTestRepository;
import com.recrutement.evaluation.QuestionRepository;
import com.recrutement.evaluation.ReponseRepository;
import com.recrutement.evaluation.TestQuestionRepository;
import com.recrutement.ia.AnalyseCvRepository;
import com.recrutement.ia.ScoreCorrespondanceRepository;
import com.recrutement.notification.NotificationRepository;
import com.recrutement.offre.OffreRepository;
import com.recrutement.onboarding.DocumentOnboardingRepository;
import com.recrutement.onboarding.DossierOnboardingRepository;
import com.recrutement.onboarding.EtapeOnboardingRepository;
import com.recrutement.onboarding.ModeleEtapeOnboardingRepository;
import com.recrutement.utilisateur.UtilisateurRepository;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.PlatformTransactionManager;

@TestConfiguration
public class MockJpaRepositoriesConfiguration {

	@Bean
	@Primary
	PlatformTransactionManager platformTransactionManager() {
		return new TransactionSansRessourceManager();
	}

	@Bean
	@Primary
	UtilisateurRepository utilisateurRepository() {
		return mock(UtilisateurRepository.class);
	}

	@Bean
	@Primary
	JetonReinitialisationRepository jetonReinitialisationRepository() {
		return mock(JetonReinitialisationRepository.class);
	}

	@Bean
	@Primary
	OffreRepository offreRepository() {
		return mock(OffreRepository.class);
	}

	@Bean
	@Primary
	CandidatureRepository candidatureRepository() {
		return mock(CandidatureRepository.class);
	}

	@Bean
	@Primary
	CommentaireRepository commentaireRepository() {
		return mock(CommentaireRepository.class);
	}

	@Bean
	@Primary
	EntretienRepository entretienRepository() {
		return mock(EntretienRepository.class);
	}

	@Bean
	@Primary
	EntretienParticipantRepository entretienParticipantRepository() {
		return mock(EntretienParticipantRepository.class);
	}

	@Bean
	@Primary
	NotificationRepository notificationRepository() {
		return mock(NotificationRepository.class);
	}

	@Bean
	@Primary
	AnalyseCvRepository analyseCvRepository() {
		return mock(AnalyseCvRepository.class);
	}

	@Bean
	@Primary
	ScoreCorrespondanceRepository scoreCorrespondanceRepository() {
		return mock(ScoreCorrespondanceRepository.class);
	}

	@Bean
	@Primary
	DossierOnboardingRepository dossierOnboardingRepository() {
		return mock(DossierOnboardingRepository.class);
	}

	@Bean
	@Primary
	DocumentOnboardingRepository documentOnboardingRepository() {
		return mock(DocumentOnboardingRepository.class);
	}

	@Bean
	@Primary
	ModeleEtapeOnboardingRepository modeleEtapeOnboardingRepository() {
		return mock(ModeleEtapeOnboardingRepository.class);
	}

	@Bean
	@Primary
	EtapeOnboardingRepository etapeOnboardingRepository() {
		return mock(EtapeOnboardingRepository.class);
	}

	@Bean
	@Primary
	QuestionRepository questionRepository() {
		return mock(QuestionRepository.class);
	}

	@Bean
	@Primary
	ChoixQuestionRepository choixQuestionRepository() {
		return mock(ChoixQuestionRepository.class);
	}

	@Bean
	@Primary
	EvaluationTestRepository evaluationTestRepository() {
		return mock(EvaluationTestRepository.class);
	}

	@Bean
	@Primary
	TestQuestionRepository testQuestionRepository() {
		return mock(TestQuestionRepository.class);
	}

	@Bean
	@Primary
	PassageTestRepository passageTestRepository() {
		return mock(PassageTestRepository.class);
	}

	@Bean
	@Primary
	ReponseRepository reponseRepository() {
		return mock(ReponseRepository.class);
	}

}