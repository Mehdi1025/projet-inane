package com.recrutement.entretien;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EntretienRepository extends JpaRepository<Entretien, UUID> {

	List<Entretien> findByCandidatureIdOrderByDebutAsc(UUID candidatureId);

	List<Entretien> findByCandidatureCandidatIdOrderByDebutAsc(UUID candidatId);

	List<Entretien> findByDebutBetweenOrderByDebutAsc(Instant du, Instant au);

	/** Entretiens d'un recruteur : ceux de ses offres ou ceux qu'il organise. */
	@Query("""
			select e from Entretien e
			where e.debut between :du and :au
			  and (e.organisateur.id = :recruteurId or e.candidature.offre.recruteur.id = :recruteurId)
			order by e.debut asc
			""")
	List<Entretien> calendrierRecruteur(
			@Param("recruteurId") UUID recruteurId, @Param("du") Instant du, @Param("au") Instant au);

}
