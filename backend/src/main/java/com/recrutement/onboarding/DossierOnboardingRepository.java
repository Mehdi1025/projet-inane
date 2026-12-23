package com.recrutement.onboarding;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DossierOnboardingRepository extends JpaRepository<DossierOnboarding, UUID> {

	boolean existsByCandidatureId(UUID candidatureId);

	List<DossierOnboarding> findAllByOrderByCreatedAtDesc();

	List<DossierOnboarding> findByMentorIdOrderByCreatedAtDesc(UUID mentorId);

	List<DossierOnboarding> findByEmployeIdOrderByCreatedAtDesc(UUID employeId);

	Optional<DossierOnboarding> findFirstByEmployeIdAndStatut(UUID employeId, StatutDossierOnboarding statut);

}
