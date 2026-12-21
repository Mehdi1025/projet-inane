package com.recrutement.notification;

import com.recrutement.common.event.CandidatureDeposeeEvent;
import com.recrutement.common.event.CandidatureStatutChangeEvent;
import com.recrutement.common.event.EntretienPlanifieEvent;
import com.recrutement.common.event.TestEnvoyeEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class NotificationEvenementListener {

	private final NotificationEvenementService notificationEvenementService;

	@Async("taskExecutor")
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void candidatureDeposee(CandidatureDeposeeEvent event) {
		notificationEvenementService.candidatureDeposee(event);
	}

	@Async("taskExecutor")
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void candidatureStatutChange(CandidatureStatutChangeEvent event) {
		notificationEvenementService.candidatureStatutChange(event);
	}

	@Async("taskExecutor")
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void entretienPlanifie(EntretienPlanifieEvent event) {
		notificationEvenementService.entretienPlanifie(event);
	}

	@Async("taskExecutor")
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void testEnvoye(TestEnvoyeEvent event) {
		notificationEvenementService.testEnvoye(event);
	}

}