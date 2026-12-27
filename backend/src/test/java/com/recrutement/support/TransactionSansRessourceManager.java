package com.recrutement.support;

import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

/**
 * Gestionnaire de transactions en mémoire pour les tests sans DataSource (context load).
 */
public class TransactionSansRessourceManager extends AbstractPlatformTransactionManager {

	@Override
	protected Object doGetTransaction() {
		return new Object();
	}

	@Override
	protected void doBegin(Object transaction, TransactionDefinition definition) {}

	@Override
	protected void doCommit(DefaultTransactionStatus status) {}

	@Override
	protected void doRollback(DefaultTransactionStatus status) {}
}