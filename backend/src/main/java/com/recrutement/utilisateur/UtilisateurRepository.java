package com.recrutement.utilisateur;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, UUID> {

	Optional<Utilisateur> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);

}