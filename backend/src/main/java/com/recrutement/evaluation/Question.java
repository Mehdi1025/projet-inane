package com.recrutement.evaluation;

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
@Table(name = "question")
public class Question extends CreatedAtEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "auteur_id", nullable = false)
	private Utilisateur auteur;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TypeQuestion type;

	@Column(nullable = false, columnDefinition = "text")
	private String enonce;

	@Column(nullable = false)
	private int points = 1;

}