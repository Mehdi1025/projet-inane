package com.recrutement.notification;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

	Page<Notification> findByDestinataire_IdOrderByCreatedAtDesc(UUID destinataireId, Pageable pageable);

	long countByDestinataire_IdAndLueFalse(UUID destinataireId);

	Optional<Notification> findByIdAndDestinataire_Id(UUID id, UUID destinataireId);

	@Modifying(clearAutomatically = true)
	@Query("UPDATE Notification n SET n.lue = true WHERE n.destinataire.id = :destinataireId AND n.lue = false")
	int marquerToutesCommeLues(@Param("destinataireId") UUID destinataireId);

}