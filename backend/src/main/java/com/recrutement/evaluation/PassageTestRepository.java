package com.recrutement.evaluation;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PassageTestRepository extends JpaRepository<PassageTest, UUID> {

	boolean existsByTestId(UUID testId);

}
