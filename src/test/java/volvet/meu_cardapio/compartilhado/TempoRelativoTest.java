package volvet.meu_cardapio.compartilhado;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class TempoRelativoTest {

	private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 22, 12, 0);

	@Test
	void menosDeUmMinutoEAgoraMesmo() {
		assertThat(TempoRelativo.desde(AGORA.minusSeconds(40), AGORA)).isEqualTo("agora mesmo");
	}

	@Test
	void minutosComSingularEPlural() {
		assertThat(TempoRelativo.desde(AGORA.minusMinutes(1), AGORA)).isEqualTo("há 1 minuto");
		assertThat(TempoRelativo.desde(AGORA.minusMinutes(18), AGORA)).isEqualTo("há 18 minutos");
		assertThat(TempoRelativo.desde(AGORA.minusMinutes(59), AGORA)).isEqualTo("há 59 minutos");
	}

	@Test
	void horasComSingularEPlural() {
		assertThat(TempoRelativo.desde(AGORA.minusMinutes(60), AGORA)).isEqualTo("há 1 hora");
		assertThat(TempoRelativo.desde(AGORA.minusHours(3), AGORA)).isEqualTo("há 3 horas");
		assertThat(TempoRelativo.desde(AGORA.minusHours(23), AGORA)).isEqualTo("há 23 horas");
	}

	@Test
	void diasComSingularEPlural() {
		assertThat(TempoRelativo.desde(AGORA.minusHours(24), AGORA)).isEqualTo("há 1 dia");
		assertThat(TempoRelativo.desde(AGORA.minusDays(30), AGORA)).isEqualTo("há 30 dias");
	}

	@Test
	void depoisDeTrintaDiasMostraAData() {
		assertThat(TempoRelativo.desde(AGORA.minusDays(31), AGORA)).isEqualTo("em 21/11/2026");
	}
}
