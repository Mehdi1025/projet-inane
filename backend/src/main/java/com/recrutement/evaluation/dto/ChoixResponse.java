package com.recrutement.evaluation.dto;

import com.recrutement.evaluation.ChoixQuestion;
import java.util.UUID;

public record ChoixResponse(UUID id, String libelle, boolean correct) {

	public static ChoixResponse depuis(ChoixQuestion c) {
		return new ChoixResponse(c.getId(), c.getLibelle(), c.isCorrect());
	}

}
