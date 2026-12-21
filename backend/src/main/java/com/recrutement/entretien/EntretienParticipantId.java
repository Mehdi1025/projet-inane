package com.recrutement.entretien;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.UUID;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode
@Embeddable
public class EntretienParticipantId implements Serializable {

	@Column(name = "entretien_id", nullable = false)
	private UUID entretienId;

	@Column(name = "utilisateur_id", nullable = false)
	private UUID utilisateurId;

	public EntretienParticipantId(UUID entretienId, UUID utilisateurId) {
		this.entretienId = entretienId;
		this.utilisateurId = utilisateurId;
	}

}