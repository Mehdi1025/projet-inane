package com.recrutement.candidature;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidatureRepository extends JpaRepository<Candidature, UUID> {

	boolean existsByOffreIdAndCandidatId(UUID offreId, UUID candidatId);

	List<Candidature> findByCandidatIdOrderByCreatedAtDesc(UUID candidatId);

	List<Candidature> findByOffreIdOrderByCreatedAtDesc(UUID offreId);

}
