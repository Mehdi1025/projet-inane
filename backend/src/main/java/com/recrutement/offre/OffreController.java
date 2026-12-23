package com.recrutement.offre;

import com.recrutement.offre.dto.OffreRequest;
import com.recrutement.offre.dto.OffreResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Back-office des offres : réservé aux RH et aux recruteurs. */
@RestController
@RequestMapping("/api/offres")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
public class OffreController {

	private final OffreService offreService;

	@GetMapping
	public List<OffreResponse> listerMesOffres() {
		return offreService.listerMesOffres();
	}

	@GetMapping("/{id}")
	public OffreResponse obtenir(@PathVariable UUID id) {
		return offreService.obtenir(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public OffreResponse creer(@Valid @RequestBody OffreRequest request) {
		return offreService.creer(request);
	}

	@PutMapping("/{id}")
	public OffreResponse modifier(@PathVariable UUID id, @Valid @RequestBody OffreRequest request) {
		return offreService.modifier(id, request);
	}

	@PatchMapping("/{id}/publier")
	public OffreResponse publier(@PathVariable UUID id) {
		return offreService.publier(id);
	}

	@PatchMapping("/{id}/cloturer")
	public OffreResponse cloturer(@PathVariable UUID id) {
		return offreService.cloturer(id);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void supprimer(@PathVariable UUID id) {
		offreService.supprimer(id);
	}

}
