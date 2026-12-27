package com.recrutement.ia.extraction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.recrutement.ia.referentiel.ReferentielCompetences;
import com.recrutement.ia.referentiel.ReferentielCompetencesService;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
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
	void listesNullDeviennentVides() {
		String json =
				"{\"competences\":null,"
						+ "\"experiences\":[{\"poste\":\"Consultant\",\"entreprise\":null,"
						+ "\"debut\":null,\"fin\":null,\"description\":null}],"
						+ "\"formations\":null}";

		CvStructure structure = lecteur.lire(json);

		assertThat(structure.competences()).isEmpty();
		assertThat(structure.formations()).isEmpty();
		assertThat(structure.experiences()).hasSize(1);
	}

	@Test
	void competencesDedoublonneesSansCasse() {
		String json =
				"{\"competences\":[\"Java\",\"java\",\"JAVA\"],"
						+ "\"experiences\":[{\"poste\":\"Dev\",\"entreprise\":null,"
						+ "\"debut\":null,\"fin\":null,\"description\":null}],"
						+ "\"formations\":[]}";

		CvStructure structure = lecteur.lire(json);

		assertThat(structure.competences()).containsExactly("Java");
	}

	@Test
	void competencesTronqueesA30() throws Exception {
		var entrees =
				IntStream.range(0, 35)
						.mapToObj(i -> new ReferentielCompetences.Entree("Skill" + i, List.of()))
						.toList();
		var referentiel = new ReferentielCompetencesService(null);
		referentiel.indexer(new ReferentielCompetences(entrees).competences());
		var lecteurLocal = new LecteurReponseCv(referentiel);

		var competences = new ArrayList<String>();
		IntStream.range(0, 35).forEach(i -> competences.add("Skill" + i));
		String listeJson = "\"" + String.join("\",\"", competences) + "\"";
		String json =
				"{\"competences\":[" + listeJson + "],"
						+ "\"experiences\":[{\"poste\":\"Dev\",\"entreprise\":null,"
						+ "\"debut\":null,\"fin\":null,\"description\":null}],"
						+ "\"formations\":[]}";

		CvStructure structure = lecteurLocal.lire(json);

		assertThat(structure.competences()).hasSize(30);
		assertThat(structure.competences().getFirst()).isEqualTo("Skill0");
		assertThat(structure.competences().getLast()).isEqualTo("Skill29");
	}

	@Test
	void isoleLePremierObjetJsonComplet() {
		String extrait =
				LecteurReponseCv.isolerPremierObjetJson(
						"aa {\"a\":1} {\"b\":2}");

		assertThat(extrait).isEqualTo("{\"a\":1}");
	}
}