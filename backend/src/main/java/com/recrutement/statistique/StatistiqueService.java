package com.recrutement.statistique;

import com.recrutement.candidature.CandidatureRepository;
import com.recrutement.candidature.StatutCandidature;
import com.recrutement.common.security.CurrentUser;
import com.recrutement.offre.OffreRepository;
import com.recrutement.offre.StatutOffre;
import com.recrutement.onboarding.DossierOnboardingRepository;
import com.recrutement.onboarding.EtapeOnboardingRepository;
import com.recrutement.onboarding.StatutDossierOnboarding;
import com.recrutement.statistique.dto.PointEvolution;
import com.recrutement.statistique.dto.TableauDeBordResponse;
import com.recrutement.statistique.dto.TableauDeBordResponse.StatsCandidatures;
import com.recrutement.statistique.dto.TableauDeBordResponse.StatsOffres;
import com.recrutement.statistique.dto.TableauDeBordResponse.StatsOnboarding;
import com.recrutement.statistique.dto.TableauDeBordResponse.StatsParOffre;
import com.recrutement.utilisateur.Role;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A8 : statistiques du recrutement et de l'onboarding.
 * La RH voit toute l'entreprise ; un recruteur ne voit que les chiffres de ses offres.
 * Les comptages sont faits en base (requêtes "group by"), le service ne fait que les mettre en forme.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatistiqueService {

	static final ZoneId FUSEAU = ZoneId.of("Europe/Paris");
	static final int MOIS_MAX = 24;

	private final OffreRepository offreRepository;
	private final CandidatureRepository candidatureRepository;
	private final DossierOnboardingRepository dossierOnboardingRepository;
	private final EtapeOnboardingRepository etapeOnboardingRepository;
	private final CurrentUser currentUser;

	public TableauDeBordResponse tableauDeBord() {
		UUID recruteurId = estRh() ? null : currentUser.id();
		return new TableauDeBordResponse(
				statsOffres(recruteurId),
				statsCandidatures(recruteurId),
				statsOnboarding(recruteurId),
				statsParOffre(recruteurId));
	}

	/** Candidatures déposées par mois sur les {@code mois} derniers mois (mois courant inclus, mois vides à 0). */
	public List<PointEvolution> evolution(int mois) {
		int nbMois = Math.max(1, Math.min(MOIS_MAX, mois));
		YearMonth courant = YearMonth.now(FUSEAU);
		YearMonth premier = courant.minusMonths(nbMois - 1L);
		Instant depuis = premier.atDay(1).atStartOfDay(FUSEAU).toInstant();

		List<Instant> dates = estRh()
				? candidatureRepository.datesDepotDepuis(depuis)
				: candidatureRepository.datesDepotDepuisPourRecruteur(depuis, currentUser.id());

		Map<YearMonth, Long> parMois = new LinkedHashMap<>();
		for (YearMonth m = premier; !m.isAfter(courant); m = m.plusMonths(1)) {
			parMois.put(m, 0L);
		}
		for (Instant date : dates) {
			parMois.computeIfPresent(YearMonth.from(date.atZone(FUSEAU)), (m, n) -> n + 1);
		}
		List<PointEvolution> points = new ArrayList<>();
		parMois.forEach((m, n) -> points.add(new PointEvolution(m.toString(), n)));
		return points;
	}

	// ----- Blocs du tableau de bord -----

	private StatsOffres statsOffres(UUID recruteurId) {
		List<Object[]> lignes = recruteurId == null
				? offreRepository.compterParStatut()
				: offreRepository.compterParStatutPourRecruteur(recruteurId);
		Map<StatutOffre, Long> parStatut = compterParStatut(StatutOffre.class, lignes);
		return new StatsOffres(somme(parStatut), parStatut);
	}

	private StatsCandidatures statsCandidatures(UUID recruteurId) {
		List<Object[]> lignes = recruteurId == null
				? candidatureRepository.compterParStatut()
				: candidatureRepository.compterParStatutPourRecruteur(recruteurId);
		Map<StatutCandidature, Long> parStatut = compterParStatut(StatutCandidature.class, lignes);
		long total = somme(parStatut);
		return new StatsCandidatures(total, parStatut,
				pourcentage(parStatut.get(StatutCandidature.ACCEPTEE), total),
				pourcentage(parStatut.get(StatutCandidature.REJETEE), total));
	}

	private StatsOnboarding statsOnboarding(UUID recruteurId) {
		List<Object[]> lignes = recruteurId == null
				? dossierOnboardingRepository.compterParStatut()
				: dossierOnboardingRepository.compterParStatutPourRecruteur(recruteurId);
		Map<StatutDossierOnboarding, Long> parStatut = compterParStatut(StatutDossierOnboarding.class, lignes);

		List<Object[]> avancements = recruteurId == null
				? etapeOnboardingRepository.avancementParDossier(StatutDossierOnboarding.EN_COURS)
				: etapeOnboardingRepository.avancementParDossierPourRecruteur(StatutDossierOnboarding.EN_COURS, recruteurId);
		double sommePourcentages = 0;
		for (Object[] ligne : avancements) {
			long etapes = nombre(ligne[1]);
			long terminees = nombre(ligne[2]);
			sommePourcentages += etapes == 0 ? 0 : terminees * 100.0 / etapes;
		}
		double moyenne = avancements.isEmpty() ? 0 : arrondi(sommePourcentages / avancements.size());

		return new StatsOnboarding(
				parStatut.get(StatutDossierOnboarding.EN_COURS),
				parStatut.get(StatutDossierOnboarding.TERMINE),
				moyenne);
	}

	private List<StatsParOffre> statsParOffre(UUID recruteurId) {
		List<Object[]> lignes = recruteurId == null
				? candidatureRepository.compterParOffre(StatutCandidature.ACCEPTEE)
				: candidatureRepository.compterParOffrePourRecruteur(StatutCandidature.ACCEPTEE, recruteurId);
		List<StatsParOffre> resultat = new ArrayList<>();
		for (Object[] ligne : lignes) {
			long candidatures = nombre(ligne[3]);
			long acceptees = nombre(ligne[4]);
			resultat.add(new StatsParOffre((UUID) ligne[0], (String) ligne[1], (StatutOffre) ligne[2],
					candidatures, acceptees, pourcentage(acceptees, candidatures)));
		}
		return resultat;
	}

	// ----- Outils -----

	/** Transforme les lignes [statut, nombre] en une table où chaque statut est présent (0 par défaut). */
	static <E extends Enum<E>> Map<E, Long> compterParStatut(Class<E> type, List<Object[]> lignes) {
		Map<E, Long> parStatut = new EnumMap<>(type);
		for (E statut : type.getEnumConstants()) {
			parStatut.put(statut, 0L);
		}
		for (Object[] ligne : lignes) {
			parStatut.put(type.cast(ligne[0]), nombre(ligne[1]));
		}
		return parStatut;
	}

	/** part / total en pourcentage, arrondi à 0,1 ; 0 si le total est nul. */
	static double pourcentage(long part, long total) {
		return total == 0 ? 0 : arrondi(part * 100.0 / total);
	}

	private static double arrondi(double valeur) {
		return Math.round(valeur * 10) / 10.0;
	}

	/** Les count() et sum() renvoient des Long (ou null si aucune ligne). */
	private static long nombre(Object valeur) {
		return valeur == null ? 0 : ((Number) valeur).longValue();
	}

	private static long somme(Map<?, Long> parStatut) {
		return parStatut.values().stream().mapToLong(Long::longValue).sum();
	}

	private boolean estRh() {
		return Role.RH.name().equals(currentUser.role());
	}

}
