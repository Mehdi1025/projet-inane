package com.recrutement.onboarding;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DossierOnboardingRepository extends JpaRepository<DossierOnboarding, UUID> {

	boolean existsByCandidatureId(UUID candidatureId);

	List<DossierOnboarding> findAllByOrderByCreatedAtDesc();

	List<DossierOnboarding> findByMentorIdOrderByCreatedAtDesc(UUID mentorId);

	List<DossierOnboarding> findByEmployeIdOrderByCreatedAtDesc(UUID employeId);

	Optional<DossierOnboarding> findFirstByEmployeIdAndStatut(UUID employeId, StatutDossierOnboarding statut);

	// ----- Statistiques (A8) : chaque ligne = [StatutDossierOnboarding, Long nombre] -----

	@Query("select d.statut, count(d) from DossierOnboarding d group by d.statut")
	List<Object[]> compterParStatut();

	@Query("select d.statut, count(d) from DossierOnboarding d where d.candidature.offre.recruteur.id = :recruteurId group by d.statut")
	List<Object[]> compterParStatutPourRecruteur(@Param("recruteurId") UUID recruteurId);

}
