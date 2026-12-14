package com.example.kottabi.services.ServiceImp;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PdfRapportServiceTest {

	@TempDir
	Path dir;

	@Test
	void onlyShortLinesAreHeadings() {
		PdfRapportService service = new PdfRapportService(dir.toString());

		assertTrue(service.isHeading("2. الحضور والمواظبة"));
		assertTrue(service.isHeading("## 3. **مستوى حفظ القرآن الكريم**:"));
		assertFalse(service.isHeading("بلغ عدد المشاركات في هذه السنة ثلاث مشاركات وكانت نتائجه جيدة."));
	}

	@Test
	void charactersMissingFromTheFontAreDropped() throws IOException {
		PdfRapportService service = new PdfRapportService(dir.toString());

		service.generatePdf("ok 🌟 ab✅c\n▪\nend", 5);

		try (PDDocument pdf = Loader.loadPDF(dir.resolve("rapport-5.pdf").toFile())) {
			String text = new PDFTextStripper().getText(pdf);
			assertTrue(text.contains("abc"), text);
			assertTrue(text.contains("end"), text);
		}
	}

	@Test
	void deletingAReportRemovesTheFileAndAcceptsAMissingOne() {
		PdfRapportService service = new PdfRapportService(dir.toString());
		service.generatePdf("الحضور جيد", 4);
		assertTrue(Files.exists(dir.resolve("rapport-4.pdf")));

		service.supprimerRapport(4);
		service.supprimerRapport(4);

		assertFalse(Files.exists(dir.resolve("rapport-4.pdf")));
	}
}
