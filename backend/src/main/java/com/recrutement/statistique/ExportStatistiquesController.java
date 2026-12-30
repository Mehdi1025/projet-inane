package com.recrutement.statistique;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/statistiques")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('RH', 'RECRUTEUR')")
public class ExportStatistiquesController {

    private final StatistiqueService statistiqueService;

    @GetMapping("/export")
    public ResponseEntity<byte[]> exporterCsv() {

        byte[] contenu = ExportStatistiquesCsv.generer(
                statistiqueService.tableauDeBord());

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"statistiques-passerelle.csv\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(contenu);
    }
}