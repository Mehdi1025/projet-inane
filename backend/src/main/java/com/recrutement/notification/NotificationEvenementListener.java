package com.recrutement.notification;

import com.recrutement.common.event.CandidatureDeposeeEvent;
import com.recrutement.common.event.CandidatureStatutChangeEvent;
import com.recrutement.common.event.EntretienPlanifieEvent;
import com.recrutement.common.event.TestEnvoyeEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class NotificationEvenementListener {

	@Async("taskExecutor")
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void candidatureDeposee(CandidatureDeposeeEvent event) {
		log.info("Événement métier CandidatureDeposeeEvent — candidatureId={}", event.candidatureId());
	}

	@Async("taskExecutor")
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void candidatureStatutChange(CandidatureStatutChangeEvent event) {
		log.info(
				"Événement métier CandidatureStatutChangeEvent — candidatureId={} {} -> {}",
				event.candidatureId(),
				event.ancienStatut(),
				event.nouveauStatut());
	}

	@Async("taskExecutor")
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void entretienPlanifie(EntretienPlanifieEvent event) {
		log.info(
				"Événement métier EntretienPlanifieEvent — entretienId={} modification={}",
				event.entretienId(),
				event.modification());
	}

	@Async("taskExecutor")
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void testEnvoye(TestEnvoyeEvent event) {
		log.info("Événement métier TestEnvoyeEvent — passageId={}", event.passageId());
	}

}