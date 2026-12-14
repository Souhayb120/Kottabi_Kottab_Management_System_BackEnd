package com.example.kottabi.services.ServiceImp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.kottabi.DTO.AI_DTO.PresenceAI;
import com.example.kottabi.enums.Statut;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The attendance summary given to the model: last month only, percentage already computed. */
class RapportPresencesTest {

	private static final LocalDate TODAY = LocalDate.of(2026, 12, 12);

	private static PresenceAI le(int month, int day, Statut statut) {
		return new PresenceAI(LocalDate.of(2026, month, day), statut);
	}

	@Test
	void countsOnlyTheLastMonth() {
		String resume = RapportServiceImpl.resumerPresences(List.of(
			le(12, 13, Statut.ABSENT), // future
			le(12, 12, Statut.PRESENT),
			le(12, 1, Statut.RETARD),
			le(11, 13, Statut.ABSENT), // first day of the period
			le(11, 12, Statut.ABSENT), // too old
			le(3, 1, Statut.ABSENT)
		), TODAY);

		assertTrue(resume.contains("من 2026-11-13 إلى 2026-12-12"), resume);
		assertTrue(resume.contains("عدد الأيام المسجلة: 3"), resume);
		assertTrue(resume.contains("نسبة الحضور: 67%"), resume);
	}

	@Test
	void saysSoWhenTheMonthIsEmpty() {
		assertEquals("لا توجد بيانات حضور للشهر الأخير",
			RapportServiceImpl.resumerPresences(List.of(le(3, 1, Statut.PRESENT)), TODAY));
	}
}
