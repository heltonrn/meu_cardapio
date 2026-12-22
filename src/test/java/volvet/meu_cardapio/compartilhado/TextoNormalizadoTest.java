package volvet.meu_cardapio.compartilhado;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextoNormalizadoTest {

	@Test
	void espacosTiraAsPontasEJuntaOsRepetidos() {
		assertThat(TextoNormalizado.espacos("  Farinha   de \t trigo ")).isEqualTo("Farinha de trigo");
		assertThat(TextoNormalizado.espacos("Sal")).isEqualTo("Sal");
	}

	@Test
	void espacosDevolveVazioParaNuloOuSoEspacos() {
		assertThat(TextoNormalizado.espacos(null)).isEmpty();
		assertThat(TextoNormalizado.espacos("   ")).isEmpty();
	}

	@Test
	void opcionalDevolveNuloQuandoNaoSobraNada() {
		assertThat(TextoNormalizado.opcional(null)).isNull();
		assertThat(TextoNormalizado.opcional("   ")).isNull();
		assertThat(TextoNormalizado.opcional("  Tipo   1 ")).isEqualTo("Tipo 1");
	}
}
