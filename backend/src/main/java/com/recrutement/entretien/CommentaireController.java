package com.recrutement.entretien;

import com.recrutement.entretien.dto.CommentaireRequest;
import com.recrutement.entretien.dto.CommentaireResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Commentaires internes sur une candidature : RH et recruteur uniquement. */
@RestController
@RequestMapping("/api/candidatures/{candidatureId}/commentaires")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
public class CommentaireController {

	private final CommentaireService commentaireService;

	@GetMapping
	public List<CommentaireResponse> lister(@PathVariable UUID candidatureId) {
		return commentaireService.lister(candidatureId);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CommentaireResponse ajouter(
			@PathVariable UUID candidatureId, @Valid @RequestBody CommentaireRequest request) {
		return commentaireService.ajouter(candidatureId, request.contenu());
	}

}
