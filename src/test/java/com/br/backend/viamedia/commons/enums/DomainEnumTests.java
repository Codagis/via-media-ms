package com.br.backend.viamedia.commons.enums;

import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testes das enumerações do domínio: todas têm rótulo e descrição, todos os estados com ciclo de vida
 * declaram as transições e as transições inválidas são recusadas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
class DomainEnumTests {

	@Test
	void everyConstantIsDescribed() {
		List<DomainEnum> constants = domainEnums().stream().flatMap(type -> Arrays.stream(type.getEnumConstants())).map(DomainEnum.class::cast).toList();
		assertThat(domainEnums()).hasSizeGreaterThan(60);
		assertThat(constants).allSatisfy(constant -> {
			assertThat(constant.getLabel()).isNotBlank();
			assertThat(constant.getDescription()).isNotBlank().endsWith(".");
		});
	}

	@Test
	void everyLifecycleStateDeclaresItsTransitions() {
		List<LifecycleEnum<?>> states = domainEnums().stream()
				.filter(LifecycleEnum.class::isAssignableFrom)
				.flatMap(type -> Arrays.stream(type.getEnumConstants()))
				.<LifecycleEnum<?>>map(LifecycleEnum.class::cast)
				.toList();
		assertThat(states).isNotEmpty().allSatisfy(state -> assertThat(state.nextStates()).isNotNull());
	}

	@Test
	void refusesInvalidTransitions() {
		assertThat(CampaignStatus.DRAFT.transitionTo(CampaignStatus.PUBLISHED)).isEqualTo(CampaignStatus.PUBLISHED);
		assertThat(CampaignStatus.COMPLETED.isTerminal()).isTrue();
		assertThatThrownBy(() -> CampaignStatus.COMPLETED.transitionTo(CampaignStatus.DRAFT))
				.isInstanceOf(DomainRuleViolationException.class)
				.hasMessageContaining("Concluída");
	}

	@Test
	void resolvesCodesIgnoringCase() {
		assertThat(DomainEnum.fromCode(CampaignStatus.class, "open")).isEqualTo(CampaignStatus.OPEN);
		assertThatThrownBy(() -> DomainEnum.fromCode(CampaignStatus.class, "unknown")).isInstanceOf(DomainRuleViolationException.class);
	}

	@SuppressWarnings("unchecked")
	private static List<Class<? extends DomainEnum>> domainEnums() {
		ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
		scanner.addIncludeFilter(new AssignableTypeFilter(DomainEnum.class));
		return scanner.findCandidateComponents("com.br.backend.viamedia").stream()
				.<Class<? extends DomainEnum>>map(definition -> (Class<? extends DomainEnum>) load(definition.getBeanClassName()))
				.filter(Class::isEnum)
				.toList();
	}

	private static Class<?> load(String className) {
		try {
			return Class.forName(className);
		}
		catch (ClassNotFoundException exception) {
			throw new IllegalStateException(exception);
		}
	}

}
