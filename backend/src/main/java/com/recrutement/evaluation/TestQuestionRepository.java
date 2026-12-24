package com.recrutement.evaluation;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TestQuestionRepository extends JpaRepository<TestQuestion, TestQuestionId> {

	List<TestQuestion> findByTest_IdOrderByOrdreAsc(UUID testId);

	boolean existsByQuestion_Id(UUID questionId);

}
