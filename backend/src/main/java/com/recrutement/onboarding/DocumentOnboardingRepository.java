package com.recrutement.onboarding;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentOnboardingRepository extends JpaRepository<DocumentOnboarding, UUID> {

	List<DocumentOnboarding> findByDossierIdOrderByLibelleAsc(UUID dossierId);

}
