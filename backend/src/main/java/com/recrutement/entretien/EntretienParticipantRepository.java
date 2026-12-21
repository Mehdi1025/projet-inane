package com.recrutement.entretien;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntretienParticipantRepository extends JpaRepository<EntretienParticipant, EntretienParticipantId> {

	List<EntretienParticipant> findByEntretien_Id(UUID entretienId);

}