package com.recrutement.stockage;

import com.recrutement.common.exception.FichierInvalideException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class FileStorageService {

	private static final byte[] ENTETE_PDF = "%PDF".getBytes();
	private static final long TAILLE_MAX_OCTETS = 5L * 1024 * 1024;

	private final Path racineStockage;

	public FileStorageService(@Value("${app.stockage.dossier}") String dossierStockage) {
		this.racineStockage = Path.of(dossierStockage).toAbsolutePath().normalize();
	}

	public String enregistrerPdf(String categorie, InputStream contenu, long tailleOctets) {
		validerCategorie(categorie);
		validerTaille(tailleOctets);
		try {
			byte[] entete = contenu.readNBytes(ENTETE_PDF.length);
			verifierSignaturePdf(entete);
			InputStream fluxComplet =
					new SequenceInputStream(new ByteArrayInputStream(entete), contenu);
			Path dossier = racineStockage.resolve(categorie);
			Files.createDirectories(dossier);
			String nomFichier = UUID.randomUUID() + ".pdf";
			Path destination = dossier.resolve(nomFichier);
			Files.copy(fluxComplet, destination, StandardCopyOption.REPLACE_EXISTING);
			return Path.of(categorie, nomFichier).toString().replace('\\', '/');
		}
		catch (IOException ex) {
			throw new IllegalStateException("Impossible d'enregistrer le fichier.", ex);
		}
	}

	public Resource lire(String cheminRelatif) {
		Path fichier = resoudreCheminSecurise(cheminRelatif);
		if (!Files.isRegularFile(fichier)) {
			throw new FichierInvalideException("Fichier introuvable.");
		}
		return new FileSystemResource(fichier);
	}

	private Path resoudreCheminSecurise(String cheminRelatif) {
		Path cible = racineStockage.resolve(cheminRelatif).normalize();
		if (!cible.startsWith(racineStockage)) {
			throw new FichierInvalideException("Chemin de fichier invalide.");
		}
		return cible;
	}

	private static void validerCategorie(String categorie) {
		if (!StringUtils.hasText(categorie) || categorie.contains("..") || categorie.contains("/")) {
			throw new FichierInvalideException("Catégorie de stockage invalide.");
		}
	}

	private static void validerTaille(long tailleOctets) {
		if (tailleOctets <= 0 || tailleOctets > TAILLE_MAX_OCTETS) {
			throw new FichierInvalideException("Le fichier dépasse la taille maximale autorisée (5 Mo).");
		}
	}

	private static void verifierSignaturePdf(byte[] entete) {
		if (entete.length < ENTETE_PDF.length || !commenceParPdf(entete)) {
			throw new FichierInvalideException("Le fichier n'est pas un PDF valide.");
		}
	}

	private static boolean commenceParPdf(byte[] entete) {
		for (int i = 0; i < ENTETE_PDF.length; i++) {
			if (entete[i] != ENTETE_PDF[i]) {
				return false;
			}
		}
		return true;
	}

}