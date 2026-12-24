package com.recrutement.evaluation;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReponseRepository extends JpaRepository<Reponse, UUID> {

	boolean existsByQuestionId(UUID questionId);

}
