package com.recrutement.ia.extraction;

/** La réponse du modèle n'est pas un JSON exploitable pour l'extraction CV. */
public class ReponseIaInvalideException extends RuntimeException {

	public ReponseIaInvalideException(String message) {
		super(message);
	}

	public ReponseIaInvalideException(String message, Throwable cause) {
		super(message, cause);
	}
}