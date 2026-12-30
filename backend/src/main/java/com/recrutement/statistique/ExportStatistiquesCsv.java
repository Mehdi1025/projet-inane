package com.recrutement.statistique;

import com.recrutement.statistique.dto.TableauDeBordResponse;
import java.nio.charset.StandardCharsets;

public final class ExportStatistiquesCsv {

    private ExportStatistiquesCsv() {
    }

    public static byte[] generer(TableauDeBordResponse stats) {

        StringBuilder csv = new StringBuilder("\uFEFF");

        ligne(csv, "Catégorie", "Indicateur", "ID offre",
                "Libellé", "Valeur", "Unité");

        // Statistiques des offres
        ligne(csv, "Offres", "Total", "", "",
                String.valueOf(stats.offres().total()), "Nombre");

        stats.offres().parStatut().forEach((statut, nombre) ->
                ligne(csv, "Offres", "Par statut", "",
                        statut.name(), String.valueOf(nombre), "Nombre"));

        // Statistiques des candidatures
        ligne(csv, "Candidatures", "Total", "", "",
                String.valueOf(stats.candidatures().total()), "Nombre");

        stats.candidatures().parStatut().forEach((statut, nombre) ->
                ligne(csv, "Candidatures", "Par statut", "",
                        statut.name(), String.valueOf(nombre), "Nombre"));

        ligne(csv, "Candidatures", "Taux de conversion", "", "",
                decimal(stats.candidatures().tauxConversion()), "%");

        ligne(csv, "Candidatures", "Taux de rejet", "", "",
                decimal(stats.candidatures().tauxRejet()), "%");

        // Statistiques de l'onboarding
        ligne(csv, "Onboarding", "En cours", "", "",
                String.valueOf(stats.onboarding().enCours()), "Nombre");

        ligne(csv, "Onboarding", "Terminés", "", "",
                String.valueOf(stats.onboarding().termines()), "Nombre");

        ligne(csv, "Onboarding", "Progression moyenne", "", "",
                decimal(stats.onboarding().progressionMoyenne()), "%");

        // Détail des candidatures par offre
        for (var offre : stats.parOffre()) {

            String id = offre.offreId().toString();

            ligne(csv, "Détail par offre", "Statut", id,
                    offre.titre(), offre.statut().name(), "");

            ligne(csv, "Détail par offre", "Candidatures", id,
                    offre.titre(), String.valueOf(offre.candidatures()),
                    "Nombre");

            ligne(csv, "Détail par offre", "Acceptées", id,
                    offre.titre(), String.valueOf(offre.acceptees()),
                    "Nombre");

            ligne(csv, "Détail par offre", "Taux de conversion", id,
                    offre.titre(), decimal(offre.tauxConversion()), "%");
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String decimal(double valeur) {
        return String.valueOf(valeur).replace('.', ',');
    }

    private static void ligne(StringBuilder csv, String... valeurs) {
        for (int i = 0; i < valeurs.length; i++) {
            if (i > 0) {
                csv.append(';');
            }
            csv.append(proteger(valeurs[i]));
        }

        csv.append("\r\n");
    }

    private static String proteger(String valeur) {
        if (valeur == null) {
            return "\"\"";
        }

        String debut = valeur.stripLeading();

        // Protection contre les formules CSV dans Excel.
        if (debut.startsWith("=")
                || debut.startsWith("+")
                || debut.startsWith("-")
                || debut.startsWith("@")
                || valeur.startsWith("\t")
                || valeur.startsWith("\r")
                || valeur.startsWith("\n")) {
            valeur = "'" + valeur;
        }

        return "\"" + valeur.replace("\"", "\"\"") + "\"";
    }
}