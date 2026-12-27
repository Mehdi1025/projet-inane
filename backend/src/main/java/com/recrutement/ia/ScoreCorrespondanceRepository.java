package com.recrutement.ia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScoreCorrespondanceRepository extends JpaRepository<ScoreCorrespondance, UUID> {

	Optional<ScoreCorrespondance> findByCandidature_Id(UUID candidatureId);

	/** Tous les scores des candidatures d'une offre, en une seule requête (évite le N+1). */
	@Query(
			"SELECT s FROM ScoreCorrespondance s JOIN FETCH s.candidature c WHERE c.offre.id = :offreId")
	List<ScoreCorrespondance> findByCandidature_Offre_Id(@Param("offreId") UUID offreId);

}