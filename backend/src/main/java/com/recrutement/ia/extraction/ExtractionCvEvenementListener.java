package com.recrutement.ia.extraction;

import com.recrutement.common.event.CandidatureDeposeeEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class ExtractionCvEvenementListener {

	private final ExtractionCvService extractionCvService;

	@Async("taskExecutor")
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void candidatureDeposee(CandidatureDeposeeEvent event) {
		extractionCvService.analyser(event.candidatureId());
	}
}