package com.recrutement.evaluation;

import com.recrutement.common.entity.BaseEntity;
import com.recrutement.utilisateur.Utilisateur;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "test")
public class EvaluationTest extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "auteur_id", nullable = false)
	private Utilisateur auteur;

	@Column(nullable = false)
	private String titre;

	@Column(columnDefinition = "text")
	private String description;

	@Column(name = "duree_minutes", nullable = false)
	private int dureeMinutes;

}