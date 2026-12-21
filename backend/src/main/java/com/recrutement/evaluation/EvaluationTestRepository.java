package com.recrutement.evaluation;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvaluationTestRepository extends JpaRepository<EvaluationTest, UUID> {
}