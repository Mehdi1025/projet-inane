package com.recrutement.ia.extraction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.recrutement.ia.referentiel.ReferentielCompetences;
import com.recrutement.ia.referentiel.ReferentielCompetencesService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LecteurReponseCvTest {

	private LecteurReponseCv lecteur;

	@BeforeEach
	void setUp() throws Exception {
		var referentiel = new ReferentielCompetencesService(null);
		referentiel.indexer(
				new ReferentielCompetences(
								List.of(
										new ReferentielCompetences.Entree("Java", List.of()),
										new ReferentielCompetences.Entree("Vue.js", List.of("Vue"))))
						.competences());
		lecteur = new LecteurReponseCv(referentiel);
	}

	@Test
	void litUnObjetJsonEntoureDeTexte() {
		String reponse =
				"Voici le résultat :\n"
						+ "{\"competences\":[\"Java\"],"
						+ "\"experiences\":[{\"poste\":\"Développeur\",\"entreprise\":\"ACME\","
						+ "\"debut\":\"2020\",\"fin\":null,\"description\":null}],"
						+ "\"formations\":[]}\nMerci.";

		CvStructure structure = lecteur.lire(reponse);

		assertThat(structure.competences()).containsExactly("Java");
		assertThat(structure.experiences()).hasSize(1);
		assertThat(structure.experiences().getFirst().poste()).isEqualTo("Développeur");
	}

	@Test
	void normaliseLesCompetencesViaLeReferentiel() {
		String json =
				"{\"competences\":[\"vue\"],"
						+ "\"experiences\":[{\"poste\":\"Dev\",\"entreprise\":null,"
						+ "\"debut\":null,\"fin\":null,\"description\":null}],"
						+ "\"formations\":[]}";

		CvStructure structure = lecteur.lire(json);

		assertThat(structure.competences()).containsExactly("Vue.js");
	}

	@Test
	void reponseVideOuSansObjetJsonEstRejetee() {
		assertThatThrownBy(() -> lecteur.lire("   "))
				.isInstanceOf(ReponseIaInvalideException.class)
				.hasMessageContaining("vide");

		assertThatThrownBy(() -> lecteur.lire("pas de json ici"))
				.isInstanceOf(ReponseIaInvalideException.class)
				.hasMessageContaining("objet JSON");
	}

	@Test
	void jsonInvalideOuSansDonneeExploitableEstRejete() {
		assertThatThrownBy(() -> lecteur.lire("{\"competences\":["))
				.isInstanceOf(ReponseIaInvalideException.class);

		assertThatThrownBy(
						() ->
								lecteur.lire(
										"{\"competences\":[],\"experiences\":[],\"formations\":[]}"))
				.isInstanceOf(ReponseIaInvalideException.class)
				.hasMessageContaining("exploitable");
	}

	@Test
	void isoleLePremierObjetJsonComplet() {
		String extrait =
				LecteurReponseCv.isolerPremierObjetJson(
						"aa {\"a\":1} {\"b\":2}");

		assertThat(extrait).isEqualTo("{\"a\":1}");
	}
}