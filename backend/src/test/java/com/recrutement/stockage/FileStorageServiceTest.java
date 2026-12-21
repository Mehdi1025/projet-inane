package com.recrutement.stockage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.recrutement.common.exception.FichierInvalideException;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileStorageServiceTest {

	@TempDir
	Path tempDir;

	private FileStorageService fileStorageService;

	@BeforeEach
	void setUp() {
		fileStorageService = new FileStorageService(tempDir.toString());
	}

	@Test
	void pdfValideAccepte() throws Exception {
		byte[] pdf = "%PDF-1.4 contenu minimal".getBytes(StandardCharsets.US_ASCII);

		String chemin = fileStorageService.enregistrerPdf("cv", new ByteArrayInputStream(pdf), pdf.length);

		assertThat(chemin).startsWith("cv/");
		assertThat(chemin).endsWith(".pdf");
		assertThat(Files.exists(tempDir.resolve(chemin))).isTrue();
	}

	@Test
	void fauxPdfRefuse() {
		byte[] contenu = "NOTPDF-data".getBytes(StandardCharsets.US_ASCII);

		assertThrows(
				FichierInvalideException.class,
				() -> fileStorageService.enregistrerPdf("cv", new ByteArrayInputStream(contenu), contenu.length));
	}

	@Test
	void fichierTropVolumineuxRefuse() {
		long tropGrand = 5L * 1024 * 1024 + 1;
		byte[] pdf = "%PDF".getBytes(StandardCharsets.US_ASCII);

		assertThrows(
				FichierInvalideException.class,
				() -> fileStorageService.enregistrerPdf("cv", new ByteArrayInputStream(pdf), tropGrand));
	}

}