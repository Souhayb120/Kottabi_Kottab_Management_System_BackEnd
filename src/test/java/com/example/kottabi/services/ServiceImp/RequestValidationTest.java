package com.example.kottabi.services.ServiceImp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.example.kottabi.DTO.ConcourDTO.ConcourRequestDTO;
import com.example.kottabi.DTO.EnseignantDTO.EnseignantRequestDTO;
import com.example.kottabi.DTO.ParticipationDTO.ParticipationRequestDTO;
import com.example.kottabi.DTO.ProgressionDTO.ProgressionRequestDTO;
import com.example.kottabi.DTO.UserDTO.ForgotPasswordRequest;
import com.example.kottabi.DTO.UserDTO.ResetPasswordRequest;
import com.example.kottabi.enums.NiveauHifz;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDate;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** The rules @Valid enforces on request bodies (the frontend can be bypassed). */
class RequestValidationTest {

	private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

	private static Set<String> invalidFields(Object dto) {
		Set<String> fields = new TreeSet<>();
		VALIDATOR.validate(dto).forEach(v -> fields.add(v.getPropertyPath().toString()));
		return fields;
	}

	private static ProgressionRequestDTO progression(String sourat, int debut, int fin) {
		return new ProgressionRequestDTO(sourat, debut, fin, 4, 3);
	}

	private static ParticipationRequestDTO participation(double note, int classement) {
		return new ParticipationRequestDTO(note, "", classement, 1, 4, 3);
	}

	@Test
	void validProgressionPasses() {
		assertEquals(Set.of(), invalidFields(progression("الفاتحة", 1, 7)));
		assertEquals(Set.of(), invalidFields(progression("البقرة", 286, 286)));
	}

	@Test
	void progressionRejectsBlankSouratReversedVersesAndOutOfRangeVerses() {
		assertEquals(Set.of("sourat"), invalidFields(progression(" ", 1, 7)));
		assertEquals(Set.of("versetFinApresDebut"), invalidFields(progression("الفاتحة", 7, 1)));
		assertEquals(Set.of("versetDebut"), invalidFields(progression("الفاتحة", 0, 7)));
		assertEquals(Set.of("versetFin"), invalidFields(progression("البقرة", 1, 287)));
		assertEquals(Set.of("eleveId", "enseignantId"), invalidFields(new ProgressionRequestDTO("الفاتحة", 1, 7, 0, 0)));
	}

	@Test
	void concoursNeedsNameDateAndLevel() {
		assertEquals(Set.of(), invalidFields(new ConcourRequestDTO("مسابقة", null, LocalDate.of(2026, 12, 1), NiveauHifz.HIFZ_15_HIZB)));
		assertEquals(Set.of("dateCreation", "niveauHifz", "nom"), invalidFields(new ConcourRequestDTO("", "", null, null)));
		assertEquals(Set.of("description"),
			invalidFields(new ConcourRequestDTO("مسابقة", "x".repeat(1001), LocalDate.of(2026, 12, 1), NiveauHifz.HIFZ_15_HIZB)));
	}

	/** Longer than the column, the insert fails and the user was told "username or email already exists". */
	@Test
	void accountFieldsFitTheirColumns() {
		assertEquals(Set.of(), invalidFields(new EnseignantRequestDTO("u", "p", "n", "a@b.ma", "0".repeat(50), null, "s", "x".repeat(1000))));
		assertEquals(Set.of("description", "tel", "username"), invalidFields(
			new EnseignantRequestDTO("u".repeat(256), "p", "n", "a@b.ma", "0".repeat(51), null, "s", "x".repeat(1001))));
	}

	@Test
	void participationNoteIsOutOf20AndRankStartsAt1() {
		assertEquals(Set.of(), invalidFields(participation(0, 1)));
		assertEquals(Set.of(), invalidFields(participation(20, 3)));
		assertEquals(Set.of("note"), invalidFields(participation(20.5, 1)));
		assertEquals(Set.of("note"), invalidFields(participation(-1, 1)));
		assertEquals(Set.of("classement"), invalidFields(participation(15, 0)));
	}

	@Test
	void resetPasswordNeedsSixDigitsAndEightCharacters() {
		assertEquals(Set.of(), invalidFields(new ResetPasswordRequest("eleve.test", "042917", "12345678")));
		assertEquals(Set.of("code"), invalidFields(new ResetPasswordRequest("eleve.test", "42917", "12345678")));
		assertEquals(Set.of("code"), invalidFields(new ResetPasswordRequest("eleve.test", "04291a", "12345678")));
		assertEquals(Set.of("newPassword"), invalidFields(new ResetPasswordRequest("eleve.test", "042917", "short")));
		assertEquals(Set.of("identifier"), invalidFields(new ForgotPasswordRequest(" ")));
	}
}
