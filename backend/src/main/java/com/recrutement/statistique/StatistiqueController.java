package com.recrutement.statistique;

import com.recrutement.statistique.dto.PointEvolution;
import com.recrutement.statistique.dto.TableauDeBordResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** A8 : statistiques pour le tableau de bord (F11) et l'export CSV (AM2). */
@RestController
@RequestMapping("/api/statistiques")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
public class StatistiqueController {

	private final StatistiqueService statistiqueService;

	/** Offres, candidatures par statut, taux de conversion, avancement des onboardings et détail par offre. */
	@GetMapping
	public TableauDeBordResponse tableauDeBord() {
		return statistiqueService.tableauDeBord();
	}

	/** Candidatures déposées par mois (6 derniers mois par défaut, 24 au maximum). */
	@GetMapping("/evolution")
	public List<PointEvolution> evolution(@RequestParam(defaultValue = "6") int mois) {
		return statistiqueService.evolution(mois);
	}

}
