package com.recrutement.ia.llm;

/** Le fournisseur IA n'est pas utilisable (clé absente, HTTP, timeout, réponse invalide). */
public class IaIndisponibleException extends RuntimeException {

	public IaIndisponibleException(String message) {
		super(message);
	}

	public IaIndisponibleException(String message, Throwable cause) {
		super(message, cause);
	}
}