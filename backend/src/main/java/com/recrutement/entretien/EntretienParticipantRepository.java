package com.recrutement.entretien;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EntretienParticipantRepository extends JpaRepository<EntretienParticipant, EntretienParticipantId> {
}