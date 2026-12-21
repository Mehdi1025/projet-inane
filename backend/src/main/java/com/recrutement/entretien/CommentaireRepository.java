package com.recrutement.entretien;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentaireRepository extends JpaRepository<Commentaire, UUID> {
}