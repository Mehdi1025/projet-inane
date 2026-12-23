package com.recrutement.offre;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface OffreRepository extends JpaRepository<Offre, UUID>, JpaSpecificationExecutor<Offre> {

	List<Offre> findByRecruteurIdOrderByCreatedAtDesc(UUID recruteurId);

	List<Offre> findAllByOrderByCreatedAtDesc();

}
