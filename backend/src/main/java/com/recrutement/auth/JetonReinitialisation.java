package com.recrutement.auth;

import com.recrutement.common.entity.CreatedAtEntity;
import com.recrutement.utilisateur.Utilisateur;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "jeton_reinitialisation")
public class JetonReinitialisation extends CreatedAtEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "utilisateur_id", nullable = false)
	private Utilisateur utilisateur;

	@Column(name = "jeton_hash", nullable = false)
	private String jetonHash;

	@Column(name = "expire_le", nullable = false)
	private Instant expireLe;

	@Column(nullable = false)
	private boolean utilise = false;

}