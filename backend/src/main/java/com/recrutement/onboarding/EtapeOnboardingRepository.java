package com.recrutement.onboarding;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EtapeOnboardingRepository extends JpaRepository<EtapeOnboarding, UUID> {

	List<EtapeOnboarding> findByDossierIdOrderByOrdreAsc(UUID dossierId);

	// ----- Statistiques (A8) : chaque ligne = [UUID dossierId, Long étapes, Long étapes terminées] -----

	@Query("""
			select e.dossier.id, count(e), sum(case when e.terminee = true then 1 else 0 end)
			from EtapeOnboarding e
			where e.dossier.statut = :statut
			group by e.dossier.id
			""")
	List<Object[]> avancementParDossier(@Param("statut") StatutDossierOnboarding statut);

	@Query("""
			select e.dossier.id, count(e), sum(case when e.terminee = true then 1 else 0 end)
			from EtapeOnboarding e
			where e.dossier.statut = :statut and e.dossier.candidature.offre.recruteur.id = :recruteurId
			group by e.dossier.id
			""")
	List<Object[]> avancementParDossierPourRecruteur(@Param("statut") StatutDossierOnboarding statut,
			@Param("recruteurId") UUID recruteurId);

}
