package volvet.meu_cardapio.compartilhado.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class PaginacaoTest {

	@Test
	void cadaPaginaMostraDezRegistros() {
		assertThat(Paginacao.TAMANHO_PAGINA).isEqualTo(10);
	}

	@ParameterizedTest
	@CsvSource({ "0, 0", "3, 3", "' 2 ', 2" })
	void numeroValidoEAceito(String texto, int esperado) {
		assertThat(Paginacao.numero(texto)).isEqualTo(esperado);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", "abc", "-1", "1.5", "99999999999999" })
	void numeroInvalidoOuNegativoViraAPrimeiraPagina(String texto) {
		assertThat(Paginacao.numero(texto)).isZero();
	}

	/** 25 registros, 10 por página = 3 páginas (0, 1 e 2). */
	private static Page<String> pagina(int numero, List<String> conteudo) {
		return new PageImpl<>(conteudo, PageRequest.of(numero, 10), 25);
	}

	@Test
	void paginaQueExisteVoltaComoVeio() {
		Page<String> segunda = pagina(1, List.of("a", "b"));

		assertThat(Paginacao.dentroDoLimite(segunda, numero -> pagina(numero, List.of("x")))).isSameAs(segunda);
	}

	@Test
	void paginaAlemDoFimBuscaAUltimaQueExiste() {
		Page<String> alemDoFim = pagina(7, List.of());

		Page<String> resultado = Paginacao.dentroDoLimite(alemDoFim, numero -> pagina(numero, List.of("ultimo")));

		assertThat(resultado.getNumber()).isEqualTo(2);
		assertThat(resultado.getContent()).containsExactly("ultimo");
	}

	@Test
	void listaSemNenhumRegistroVoltaVazia() {
		Page<String> vazia = Page.empty();

		assertThat(Paginacao.dentroDoLimite(vazia, numero -> pagina(numero, List.of("x")))).isSameAs(vazia);
	}
}
