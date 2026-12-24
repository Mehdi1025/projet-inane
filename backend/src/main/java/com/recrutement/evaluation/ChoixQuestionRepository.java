package com.recrutement.evaluation;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChoixQuestionRepository extends JpaRepository<ChoixQuestion, UUID> {

	List<ChoixQuestion> findByQuestionIdOrderByLibelleAsc(UUID questionId);

	void deleteByQuestionId(UUID questionId);

}
