package com.recrutement.ia.extraction;

import com.recrutement.stockage.FileStorageService;
import java.io.IOException;
import java.io.InputStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PdfBoxExtracteurTexteCv implements ExtracteurTexteCv {

	private final FileStorageService fileStorageService;

	@Override
	public String extraireTexte(String cheminRelatifCv) {
		try {
			Resource resource = fileStorageService.lire(cheminRelatifCv);
			try (InputStream in = resource.getInputStream();
					PDDocument document = Loader.loadPDF(in.readAllBytes())) {
				return new PDFTextStripper().getText(document);
			}
		}
		catch (IOException ex) {
			log.warn("Extraction texte CV impossible pour chemin={}", cheminRelatifCv, ex);
			return "";
		}
		catch (RuntimeException ex) {
			log.warn("Lecture CV impossible pour chemin={}", cheminRelatifCv, ex);
			return "";
		}
	}

}