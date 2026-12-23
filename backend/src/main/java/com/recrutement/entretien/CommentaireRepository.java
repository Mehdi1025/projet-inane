package com.recrutement.entretien;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentaireRepository extends JpaRepository<Commentaire, UUID> {

	List<Commentaire> findByCandidatureIdOrderByCreatedAtAsc(UUID candidatureId);

}
