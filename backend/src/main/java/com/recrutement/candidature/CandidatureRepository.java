package com.recrutement.candidature;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CandidatureRepository extends JpaRepository<Candidature, UUID> {

	boolean existsByOffreIdAndCandidatId(UUID offreId, UUID candidatId);

	List<Candidature> findByCandidatIdOrderByCreatedAtDesc(UUID candidatId);

	List<Candidature> findByOffreIdOrderByCreatedAtDesc(UUID offreId);

	/** Moyenne (sur 100) des tests corrigés de la candidature, ou null s'il n'y en a pas (A7). */
	@Query("select avg(p.scoreTotal) from PassageTest p where p.candidature.id = :candidatureId and p.scoreTotal is not null")
	Double scoreMoyenTestsBrut(@Param("candidatureId") UUID candidatureId);

	default BigDecimal scoreMoyenTests(UUID candidatureId) {
		Double moyenne = scoreMoyenTestsBrut(candidatureId);
		return moyenne == null ? null : BigDecimal.valueOf(moyenne).setScale(2, java.math.RoundingMode.HALF_UP);
	}

	// ----- Statistiques (A8) -----

	/** Chaque ligne = [StatutCandidature, Long nombre]. */
	@Query("select c.statut, count(c) from Candidature c group by c.statut")
	List<Object[]> compterParStatut();

	@Query("select c.statut, count(c) from Candidature c where c.offre.recruteur.id = :recruteurId group by c.statut")
	List<Object[]> compterParStatutPourRecruteur(@Param("recruteurId") UUID recruteurId);

	/** Chaque ligne = [UUID offreId, String titre, StatutOffre, Long candidatures, Long acceptées]. */
	@Query("""
			select o.id, o.titre, o.statut, count(c), sum(case when c.statut = :acceptee then 1 else 0 end)
			from Candidature c join c.offre o
			group by o.id, o.titre, o.statut
			order by count(c) desc
			""")
	List<Object[]> compterParOffre(@Param("acceptee") StatutCandidature acceptee);

	@Query("""
			select o.id, o.titre, o.statut, count(c), sum(case when c.statut = :acceptee then 1 else 0 end)
			from Candidature c join c.offre o
			where o.recruteur.id = :recruteurId
			group by o.id, o.titre, o.statut
			order by count(c) desc
			""")
	List<Object[]> compterParOffrePourRecruteur(@Param("acceptee") StatutCandidature acceptee,
			@Param("recruteurId") UUID recruteurId);

	/** Dates de dépôt depuis une date donnée (regroupées par mois dans le service). */
	@Query("select c.createdAt from Candidature c where c.createdAt >= :depuis")
	List<Instant> datesDepotDepuis(@Param("depuis") Instant depuis);

	@Query("select c.createdAt from Candidature c where c.createdAt >= :depuis and c.offre.recruteur.id = :recruteurId")
	List<Instant> datesDepotDepuisPourRecruteur(@Param("depuis") Instant depuis, @Param("recruteurId") UUID recruteurId);

}
