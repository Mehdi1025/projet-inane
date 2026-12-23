package com.recrutement.ia;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScoreCorrespondanceRepository extends JpaRepository<ScoreCorrespondance, UUID> {

	Optional<ScoreCorrespondance> findByCandidature_Id(UUID candidatureId);

}