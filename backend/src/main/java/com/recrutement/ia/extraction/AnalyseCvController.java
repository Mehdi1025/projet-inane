package com.recrutement.ia.extraction;

import com.recrutement.ia.extraction.dto.AnalyseCvResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/candidatures")
@RequiredArgsConstructor
public class AnalyseCvController {

	private final AnalyseCvService analyseCvService;

	@GetMapping("/{id}/analyse-cv")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public AnalyseCvResponse obtenir(@PathVariable UUID id) {
		return analyseCvService.obtenir(id);
	}

	@PostMapping("/{id}/analyse-cv/relancer")
	@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
	public AnalyseCvResponse relancer(@PathVariable UUID id) {
		return analyseCvService.relancer(id);
	}
}