package com.recrutement.offre;

import com.recrutement.common.entity.BaseEntity;
import com.recrutement.utilisateur.Utilisateur;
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
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "offre")
public class Offre extends BaseEntity {

	@Column(nullable = false)
	private String titre;

	@Column(nullable = false, columnDefinition = "text")
	private String description;

	@Column(nullable = false)
	private String lieu;

	@Enumerated(EnumType.STRING)
	@Column(name = "type_contrat", nullable = false, length = 20)
	private TypeContrat typeContrat;

	@Column(name = "salaire_min", precision = 12, scale = 2)
	private BigDecimal salaireMin;

	@Column(name = "salaire_max", precision = 12, scale = 2)
	private BigDecimal salaireMax;

	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(columnDefinition = "text[]")
	private List<String> competences;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatutOffre statut;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recruteur_id", nullable = false)
	private Utilisateur recruteur;

	@Column(name = "publiee_le")
	private Instant publieeLe;

}