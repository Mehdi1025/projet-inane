package com.recrutement.statistique;

import static org.assertj.core.api.Assertions.assertThat;

import com.recrutement.candidature.StatutCandidature;
import com.recrutement.offre.StatutOffre;
import com.recrutement.statistique.dto.TableauDeBordResponse;
import com.recrutement.statistique.dto.TableauDeBordResponse.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ExportStatistiquesCsvTest {

    private TableauDeBordResponse statistiques(
            List<StatsParOffre> details) {

        return new TableauDeBordResponse(
                new StatsOffres(
                        2, Map.of(StatutOffre.PUBLIEE, 2L)),
                new StatsCandidatures(
                        10,
                        Map.of(
                                StatutCandidature.ACCEPTEE, 2L,
                                StatutCandidature.REJETEE, 3L,
                                StatutCandidature.RECUE, 5L),
                        20.0, 30.0),
                new StatsOnboarding(2, 1, 75.0),
                details);
    }

    private String exporter(TableauDeBordResponse stats) {
        return new String(
                ExportStatistiquesCsv.generer(stats),
                StandardCharsets.UTF_8);
    }

    @Test
    void leCsvContientLesStatistiques() {

        String csv = exporter(statistiques(List.of()));

        assertThat(csv)
                .startsWith("\uFEFF\"Catégorie\";\"Indicateur\"")
                .contains("\"Offres\";\"Total\";\"\";\"\";\"2\"")
                .contains("\"ACCEPTEE\";\"2\"")
                .contains("\"REJETEE\";\"3\"")
                .contains("\"20,0\";\"%\"")
                .contains("\"30,0\";\"%\"")
                .contains("\"75,0\";\"%\"");
    }

    @Test
    void leCsvContientLeDetailDesOffres() {

        UUID id = UUID.randomUUID();

        String csv = exporter(statistiques(List.of(
                new StatsParOffre(
                        id,
                        "Développeur Java",
                        StatutOffre.PUBLIEE,
                        4, 1, 25.0))));

        assertThat(csv)
                .contains(id.toString())
                .contains("Développeur Java")
                .contains("\"25,0\";\"%\"");
    }

    @Test
    void lesGuillemetsSontCorrectementEchappes() {

        String csv = exporter(statistiques(List.of(
                new StatsParOffre(
                        UUID.randomUUID(),
                        "Développeur \"Java\"; senior",
                        StatutOffre.PUBLIEE,
                        4, 1, 25.0))));

        assertThat(csv)
                .contains("\"Développeur \"\"Java\"\"; senior\"");
    }

    @Test
    void lesFormulesCsvSontNeutralisees() {

        String csv = exporter(statistiques(List.of(
                new StatsParOffre(
                        UUID.randomUUID(),
                        "=1+1",
                        StatutOffre.PUBLIEE,
                        4, 1, 25.0))));

        assertThat(csv).contains("\"'=1+1\"");
    }
}