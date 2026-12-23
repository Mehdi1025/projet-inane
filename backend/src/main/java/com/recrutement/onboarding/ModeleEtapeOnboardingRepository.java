package com.recrutement.onboarding;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModeleEtapeOnboardingRepository extends JpaRepository<ModeleEtapeOnboarding, UUID> {

	List<ModeleEtapeOnboarding> findAllByOrderByOrdreAsc();

	boolean existsByOrdre(int ordre);

}
