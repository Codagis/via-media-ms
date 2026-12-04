package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testes unitários dos value objects partilhados: normalização e validação de NIF, IBAN, e-mail,
 * matrícula, dinheiro, intervalos de datas e referências a ficheiros na nuvem.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
class ValueObjectTests {

	@Test
	void validatesPortugueseTaxNumberCheckDigit() {
		assertThat(TaxNumber.of("501000003").value()).isEqualTo("501000003");
		assertThatThrownBy(() -> TaxNumber.of("501000004")).isInstanceOf(DomainRuleViolationException.class);
	}

	@Test
	void normalizesAndValidatesIban() {
		Iban iban = Iban.of("pt50 0002 0123 1234 5678 9015 4");
		assertThat(iban.value()).isEqualTo("PT50000201231234567890154");
		assertThat(iban.masked()).isEqualTo("PT•••• 0154");
		assertThatThrownBy(() -> Iban.of("PT50000201231234567890155")).isInstanceOf(DomainRuleViolationException.class);
	}

	@Test
	void normalizesEmailAndPlate() {
		assertThat(EmailAddress.of(" Ana@Example.PT ").value()).isEqualTo("ana@example.pt");
		assertThat(LicensePlate.of("aa 00 bb").value()).isEqualTo("AA-00-BB");
	}

	@Test
	void keepsMoneyNonNegativeWithTwoDecimals() {
		assertThat(Money.euros("10.005").amount()).isEqualByComparingTo("10.00");
		assertThat(Money.euros("5").times(3)).isEqualTo(Money.euros("15.00"));
		assertThatThrownBy(() -> Money.euros("-1")).isInstanceOf(DomainRuleViolationException.class);
	}

	@Test
	void detectsOverlappingDateRanges() {
		DateRange january = DateRange.of(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31));
		DateRange lateJanuary = DateRange.of(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 10));
		assertThat(january.overlaps(lateJanuary)).isTrue();
		assertThat(january.days()).isEqualTo(31);
		assertThatThrownBy(() -> DateRange.of(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 1, 1))).isInstanceOf(DomainRuleViolationException.class);
	}

	@Test
	void requiresSecureFileLinks() {
		assertThatThrownBy(() -> FileReference.of(java.util.UUID.randomUUID(), "http://cdn.viamedia.pt/a.png"))
				.isInstanceOf(DomainRuleViolationException.class);
	}

}
