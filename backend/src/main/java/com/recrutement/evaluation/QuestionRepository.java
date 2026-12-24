package com.recrutement.evaluation;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionRepository extends JpaRepository<Question, UUID> {

	List<Question> findAllByOrderByCreatedAtDesc();

	List<Question> findByTypeOrderByCreatedAtDesc(TypeQuestion type);

}
