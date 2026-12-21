package com.recrutement.notification;

import com.recrutement.common.entity.CreatedAtEntity;
import com.recrutement.utilisateur.Utilisateur;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "notification")
public class Notification extends CreatedAtEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "destinataire_id", nullable = false)
	private Utilisateur destinataire;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private TypeNotification type;

	@Column(nullable = false)
	private String titre;

	@Column(nullable = false, columnDefinition = "text")
	private String message;

	@Column(length = 512)
	private String lien;

	@Column(nullable = false)
	private boolean lue = false;

}