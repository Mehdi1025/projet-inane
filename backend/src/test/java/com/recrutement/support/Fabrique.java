package com.recrutement.support;

import com.recrutement.candidature.Candidature;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.evaluation.ChoixQuestion;
import com.recrutement.evaluation.EvaluationTest;
import com.recrutement.evaluation.PassageTest;
import com.recrutement.evaluation.Question;
import com.recrutement.evaluation.StatutPassageTest;
import com.recrutement.evaluation.TypeQuestion;
import com.recrutement.offre.Offre;
import com.recrutement.offre.StatutOffre;
import com.recrutement.offre.TypeContrat;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.UUID;

/** Petits objets de test prêts à l'emploi (sans base de données). */
public final class Fabrique {

	private Fabrique() {
	}

	public static Utilisateur utilisateur(Role role) {
		Utilisateur u = new Utilisateur();
		u.setId(UUID.randomUUID());
		u.setRole(role);
		u.setEmail(role.name().toLowerCase() + "@test.fr");
		u.setPrenom("Prénom");
		u.setNom(role.name());
		u.setActif(true);
		return u;
	}

	public static Offre offre(Utilisateur recruteur, StatutOffre statut) {
		Offre o = new Offre();
		o.setId(UUID.randomUUID());
		o.setTitre("Développeur Java");
		o.setDescription("Description");
		o.setLieu("Paris");
		o.setTypeContrat(TypeContrat.CDI);
		o.setCompetences(new ArrayList<>());
		o.setStatut(statut);
		o.setRecruteur(recruteur);
		return o;
	}

	public static Candidature candidature(Offre offre, Utilisateur candidat, StatutCandidature statut) {
		Candidature c = new Candidature();
		c.setId(UUID.randomUUID());
		c.setOffre(offre);
		c.setCandidat(candidat);
		c.setStatut(statut);
		c.setCvChemin("cv/test.pdf");
		return c;
	}

	public static Question question(TypeQuestion type, int points, Utilisateur auteur) {
		Question q = new Question();
		q.setId(UUID.randomUUID());
		q.setType(type);
		q.setEnonce("Énoncé");
		q.setPoints(points);
		q.setAuteur(auteur);
		return q;
	}

	public static ChoixQuestion choix(Question question, String libelle, boolean correct) {
		ChoixQuestion c = new ChoixQuestion();
		c.setId(UUID.randomUUID());
		c.setQuestion(question);
		c.setLibelle(libelle);
		c.setCorrect(correct);
		return c;
	}

	public static EvaluationTest test(Utilisateur auteur, int dureeMinutes) {
		EvaluationTest t = new EvaluationTest();
		t.setId(UUID.randomUUID());
		t.setTitre("Test Java");
		t.setDureeMinutes(dureeMinutes);
		t.setAuteur(auteur);
		return t;
	}

	public static PassageTest passage(EvaluationTest test, Candidature candidature, StatutPassageTest statut) {
		PassageTest p = new PassageTest();
		p.setId(UUID.randomUUID());
		p.setTest(test);
		p.setCandidature(candidature);
		p.setStatut(statut);
		p.setDateLimite(Instant.now().plus(7, ChronoUnit.DAYS));
		return p;
	}

}
