package com.recrutement.offre;

import org.springframework.data.jpa.domain.Specification;

/** Filtres de recherche des offres (lieu, type de contrat, mot-clé). */
final class OffreSpecifications {

	private OffreSpecifications() {
	}

	static Specification<Offre> statut(StatutOffre statut) {
		return (root, query, cb) -> cb.equal(root.get("statut"), statut);
	}

	static Specification<Offre> lieu(String lieu) {
		if (lieu == null || lieu.isBlank()) {
			return null;
		}
		return (root, query, cb) -> cb.like(cb.lower(root.get("lieu")), "%" + lieu.trim().toLowerCase() + "%");
	}

	static Specification<Offre> typeContrat(TypeContrat typeContrat) {
		if (typeContrat == null) {
			return null;
		}
		return (root, query, cb) -> cb.equal(root.get("typeContrat"), typeContrat);
	}

	static Specification<Offre> motCle(String motCle) {
		if (motCle == null || motCle.isBlank()) {
			return null;
		}
		String motif = "%" + motCle.trim().toLowerCase() + "%";
		return (root, query, cb) -> cb.or(
				cb.like(cb.lower(root.get("titre")), motif),
				cb.like(cb.lower(root.get("description")), motif));
	}

}
