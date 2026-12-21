package com.recrutement.onboarding;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtapeOnboardingRepository extends JpaRepository<EtapeOnboarding, UUID> {
}