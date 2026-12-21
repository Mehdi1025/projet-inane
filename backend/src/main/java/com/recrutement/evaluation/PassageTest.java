package com.recrutement.evaluation;

import com.recrutement.candidature.Candidature;
import com.recrutement.common.entity.CreatedAtEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "passage_test")
public class PassageTest extends CreatedAtEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "test_id", nullable = false)
	private EvaluationTest test;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "candidature_id", nullable = false)
	private Candidature candidature;

	@Column(name = "date_limite", nullable = false)
	private Instant dateLimite;

	@Column(name = "debut_le")
	private Instant debutLe;

	@Column(name = "fin_le")
	private Instant finLe;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatutPassageTest statut;

	@Column(name = "score_auto")
	private Integer scoreAuto;

	@Column(name = "score_manuel")
	private Integer scoreManuel;

	@Column(name = "score_total", precision = 6, scale = 2)
	private BigDecimal scoreTotal;

}