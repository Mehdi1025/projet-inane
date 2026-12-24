package com.recrutement.candidature;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CandidatureRepository extends JpaRepository<Candidature, UUID> {

	boolean existsByOffreIdAndCandidatId(UUID offreId, UUID candidatId);

	List<Candidature> findByCandidatIdOrderByCreatedAtDesc(UUID candidatId);

	List<Candidature> findByOffreIdOrderByCreatedAtDesc(UUID offreId);

	/** Moyenne (sur 100) des tests corrigés de la candidature, ou null s'il n'y en a pas (A7). */
	@Query("select avg(p.scoreTotal) from PassageTest p where p.candidature.id = :candidatureId and p.scoreTotal is not null")
	Double scoreMoyenTestsBrut(@Param("candidatureId") UUID candidatureId);

	default BigDecimal scoreMoyenTests(UUID candidatureId) {
		Double moyenne = scoreMoyenTestsBrut(candidatureId);
		return moyenne == null ? null : BigDecimal.valueOf(moyenne).setScale(2, java.math.RoundingMode.HALF_UP);
	}

}
