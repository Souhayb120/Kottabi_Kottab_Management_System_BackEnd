package com.example.kottabi.controller;

import com.example.kottabi.services.RapportService;
import com.example.kottabi.services.ServiceImp.PdfRapportService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** AI-written student reports. The prompts live in src/main/resources/prompts/. */
@RestController
@RequestMapping("/api/ai/rapport")
public class RapportController {

	private final RapportService rapportService;
	private final PdfRapportService pdfRapportService;

	public RapportController(RapportService rapportService, PdfRapportService pdfRapportService) {
		this.rapportService = rapportService;
		this.pdfRapportService = pdfRapportService;
	}

	@PostMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public String genererRapport(@PathVariable long id) {
		rapportService.genererRapport(id);
		return "PDF report generated successfully for student " + id;
	}

	@GetMapping("/{id}/file")
	@PreAuthorize("hasAnyRole('ADMIN','ENSEIGNANT')")
	public ResponseEntity<Resource> telechargerRapport(@PathVariable long id) {
		Resource resource = new FileSystemResource(pdfRapportService.getRapportFile(id));
		return ResponseEntity.ok()
			.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=rapport-" + id + ".pdf")
			.contentType(MediaType.APPLICATION_PDF)
			.body(resource);
	}
}
