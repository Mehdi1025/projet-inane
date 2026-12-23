package com.recrutement.offre;

import com.recrutement.offre.dto.OffreResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springdoc.core.annotations.ParameterObject;

/** Offres publiées, visibles sans connexion (route publique dans SecurityConfig). */
@RestController
@RequestMapping("/api/offres/publiques")
@RequiredArgsConstructor
public class OffrePubliqueController {

	private final OffreService offreService;

	@GetMapping
	public Page<OffreResponse> rechercher(
			@RequestParam(required = false) String lieu,
			@RequestParam(required = false) TypeContrat typeContrat,
			@RequestParam(required = false) String motCle,
			@ParameterObject @PageableDefault(size = 10, sort = "publieeLe", direction = Sort.Direction.DESC) Pageable pageable) {
		return offreService.rechercherPubliques(lieu, typeContrat, motCle, pageable);
	}

	@GetMapping("/{id}")
	public OffreResponse obtenir(@PathVariable UUID id) {
		return offreService.obtenirPublique(id);
	}

}
