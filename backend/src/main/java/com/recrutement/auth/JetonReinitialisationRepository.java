package com.recrutement.auth;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JetonReinitialisationRepository extends JpaRepository<JetonReinitialisation, UUID> {

	Optional<JetonReinitialisation> findTopByUtilisateurIdAndUtiliseFalseOrderByCreatedAtDesc(UUID utilisateurId);

	Optional<JetonReinitialisation> findByJetonHashAndUtiliseFalseAndExpireLeAfter(
			String jetonHash, Instant maintenant);

}