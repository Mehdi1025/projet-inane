package com.recrutement.ia;

import com.recrutement.candidature.Candidature;
import com.recrutement.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "score_correspondance")
public class ScoreCorrespondance extends BaseEntity {

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "candidature_id", nullable = false, unique = true)
	private Candidature candidature;

	@Column(name = "score_mots_cles", nullable = false)
	private int scoreMotsCles;

	@Column(name = "score_ia")
	private Integer scoreIa;

	@Column(columnDefinition = "text")
	private String explication;

}