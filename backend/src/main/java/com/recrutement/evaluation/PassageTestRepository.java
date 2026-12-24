package com.recrutement.evaluation;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PassageTestRepository extends JpaRepository<PassageTest, UUID> {

	boolean existsByTestId(UUID testId);

	boolean existsByTestIdAndCandidatureId(UUID testId, UUID candidatureId);

	List<PassageTest> findByCandidatureIdOrderByCreatedAtDesc(UUID candidatureId);

	List<PassageTest> findByCandidatureCandidatIdOrderByCreatedAtDesc(UUID candidatId);

}
