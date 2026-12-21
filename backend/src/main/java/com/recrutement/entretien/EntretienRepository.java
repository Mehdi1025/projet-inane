package com.recrutement.entretien;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntretienRepository extends JpaRepository<Entretien, UUID> {
}