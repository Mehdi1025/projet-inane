package com.recrutement.ia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScoreCorrespondanceRepository extends JpaRepository<ScoreCorrespondance, UUID> {

	Optional<ScoreCorrespondance> findByCandidature_Id(UUID candidatureId);

	/** Tous les scores des candidatures d'une offre, en une seule requête (évite le N+1). */
	List<ScoreCorrespondance> findByCandidature_Offre_Id(UUID offreId);

}