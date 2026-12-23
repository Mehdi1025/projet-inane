package com.recrutement.ia;

import com.recrutement.common.event.CandidatureDeposeeEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class ScoreMotsClesEvenementListener {

	private final ScoreMotsClesService scoreMotsClesService;

	@Async("taskExecutor")
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void candidatureDeposee(CandidatureDeposeeEvent event) {
		scoreMotsClesService.calculerPourCandidature(event.candidatureId());
	}

}