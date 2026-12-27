package com.recrutement.ia.extraction;

import com.recrutement.common.exception.NotFoundException;
import com.recrutement.ia.AccesCandidatureIa;
import com.recrutement.ia.AnalyseCvRepository;
import com.recrutement.ia.extraction.dto.AnalyseCvResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AnalyseCvService {

	private final AnalyseCvRepository analyseCvRepository;
	private final AccesCandidatureIa accesCandidatureIa;
	private final ExtractionCvService extractionCvService;

	@Transactional(readOnly = true)
	public AnalyseCvResponse obtenir(UUID candidatureId) {
		accesCandidatureIa.chargerEtVerifierAcces(candidatureId);
		return analyseCvRepository
				.findByCandidature_Id(candidatureId)
				.map(AnalyseCvResponse::depuis)
				.orElseThrow(() -> new NotFoundException("Analyse pas encore disponible."));
	}

	public AnalyseCvResponse relancer(UUID candidatureId) {
		accesCandidatureIa.chargerEtVerifierAcces(candidatureId);
		extractionCvService.relancer(candidatureId);
		return obtenir(candidatureId);
	}
}