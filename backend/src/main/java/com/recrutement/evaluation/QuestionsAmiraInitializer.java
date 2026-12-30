
package com.recrutement.evaluation;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recrutement.evaluation.dto.ChoixRequest;
import com.recrutement.evaluation.dto.QuestionRequest;
import com.recrutement.utilisateur.Role;
import com.recrutement.utilisateur.Utilisateur;
import com.recrutement.utilisateur.UtilisateurRepository;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Banque AM7 chargée en dev si la banque est vide. */
@Slf4j
@Component
@Profile("dev")
@Order(11)
@RequiredArgsConstructor
class QuestionsAmiraInitializer implements CommandLineRunner {

    private final QuestionRepository questionRepository;
    private final QuestionService questionService;
    private final UtilisateurRepository utilisateurRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    @Transactional
    public void run(String... args) {

        if (questionRepository.count() > 0) {
            return;
        }

        Utilisateur auteur = utilisateurRepository
                .findByEmailIgnoreCase("rh@demo.fr")
                .orElseGet(() -> utilisateurRepository.findAll().stream()
                        .filter(u -> u.getRole() == Role.RH)
                        .findFirst()
                        .orElse(null));

        if (auteur == null) {
            log.warn("Aucun compte RH : questions AM7 non importées.");
            return;
        }

        List<QuestionRequest> questions;

        try (InputStream in = new ClassPathResource(
                "demo/questions-am7.json").getInputStream()) {

            List<QuestionAm7Json> seeds = objectMapper.readValue(
                    in, new TypeReference<>() {});

            if (seeds == null || seeds.isEmpty()) {
                log.warn("La banque de questions AM7 est vide.");
                return;
            }

            questions = seeds.stream()
                    .map(this::convertir)
                    .toList();

        } catch (IOException | IllegalArgumentException e) {
            log.warn("Impossible de charger la banque AM7 : {}",
                    e.getMessage());
            return;
        }

        for (QuestionRequest question : questions) {
            questionService.creerPour(auteur, question);
        }

        log.info("{} questions AM7 importées dans la banque.",
                questions.size());
    }

    private QuestionRequest convertir(QuestionAm7Json seed) {

        if (seed == null || seed.type() == null
                || seed.enonce() == null || seed.enonce().isBlank()
                || seed.points() == null || seed.points() < 0
                || seed.points() > 100) {
            throw new IllegalArgumentException(
                    "Question AM7 invalide.");
        }

        List<ChoixRequest> choix = seed.choix() == null
                ? List.of()
                : seed.choix().stream().map(c -> {
                    if (c == null || c.libelle() == null
                            || c.libelle().isBlank()
                            || c.libelle().length() > 512) {
                        throw new IllegalArgumentException(
                                "Choix AM7 invalide.");
                    }

                    return new ChoixRequest(
                            c.libelle(), c.correct());
                }).toList();

        switch (seed.type()) {
            case QCM -> {
                if (choix.size() < 2
                        || choix.stream().noneMatch(ChoixRequest::correct)) {
                    throw new IllegalArgumentException(
                            "QCM AM7 invalide.");
                }
            }

            case OUVERTE -> {
                if (!choix.isEmpty()) {
                    throw new IllegalArgumentException(
                            "Une question ouverte ne doit pas avoir de choix.");
                }
            }

            case PERSONNALITE -> {
                if (choix.size() < 2) {
                    throw new IllegalArgumentException(
                            "Question de personnalité AM7 invalide.");
                }
            }
        }

        return new QuestionRequest(
                seed.type(), seed.enonce(), seed.points(), choix);
    }

    private record ChoixAm7Json(
            String libelle, boolean correct) {
    }

    private record QuestionAm7Json(
            String refAm7,
            TypeQuestion type,
            String enonce,
            Integer points,
            List<ChoixAm7Json> choix) {
    }
}
