package com.recrutement.ia;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScoreCorrespondanceRepository extends JpaRepository<ScoreCorrespondance, UUID> {
}