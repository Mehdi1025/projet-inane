package com.recrutement.ia;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnalyseCvRepository extends JpaRepository<AnalyseCv, UUID> {

	Optional<AnalyseCv> findByCandidature_Id(UUID candidatureId);
}