package com.recrutement.offre;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OffreRepository extends JpaRepository<Offre, UUID>, JpaSpecificationExecutor<Offre> {

	List<Offre> findByRecruteurIdOrderByCreatedAtDesc(UUID recruteurId);

	List<Offre> findAllByOrderByCreatedAtDesc();

	// ----- Statistiques (A8) : chaque ligne = [StatutOffre, Long nombre] -----

	@Query("select o.statut, count(o) from Offre o group by o.statut")
	List<Object[]> compterParStatut();

	@Query("select o.statut, count(o) from Offre o where o.recruteur.id = :recruteurId group by o.statut")
	List<Object[]> compterParStatutPourRecruteur(@Param("recruteurId") UUID recruteurId);

}
