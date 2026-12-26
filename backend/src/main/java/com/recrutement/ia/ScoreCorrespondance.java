package com.recrutement.ia;

import com.recrutement.candidature.Candidature;
import com.recrutement.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "score_correspondance")
public class ScoreCorrespondance extends BaseEntity {

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "candidature_id", nullable = false, unique = true)
	private Candidature candidature;

	@Column(name = "score_mots_cles")
	private Integer scoreMotsCles;

	@Column(name = "score_ia")
	private Integer scoreIa;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatutScore statut;

	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(name = "competences_trouvees", columnDefinition = "text[]", nullable = false)
	private List<String> competencesTrouvees = new ArrayList<>();

	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(name = "competences_manquantes", columnDefinition = "text[]", nullable = false)
	private List<String> competencesManquantes = new ArrayList<>();

	@Column(columnDefinition = "text")
	private String explication;

}