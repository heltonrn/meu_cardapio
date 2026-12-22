package volvet.meu_cardapio.categoria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import volvet.meu_cardapio.compartilhado.excecao.NomeEmUsoException;
import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;

/**
 * Regras de negócio de categorias. Teste de unidade: repositório
 * simulado, mapeador (MapStruct) de verdade e relógio parado.
 */
class CategoriaServiceTest {

	private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"),
			ZoneId.of("America/Sao_Paulo"));
	private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 22, 12, 0);
	private static final LocalDateTime ANTES = LocalDateTime.of(2026, 1, 10, 8, 0);

	private CategoriaRepository repository;
	private CategoriaService service;

	@BeforeEach
	void preparar() {
		repository = mock(CategoriaRepository.class);
		service = new CategoriaService(repository, Mappers.getMapper(CategoriaMapper.class), RELOGIO);
		when(repository.save(any(Categoria.class))).then(returnsFirstArg());
	}

	private static CategoriaFormulario formulario(String nome) {
		CategoriaFormulario formulario = new CategoriaFormulario();
		formulario.setNome(nome);
		formulario.setIcone("🍝");
		return formulario;
	}

	/** Um registro como se já estivesse gravado, com id 7. */
	private Categoria gravado(String nome) {
		Categoria categoria = new Categoria();
		categoria.setId(7L);
		categoria.setNome(nome);
		categoria.setAtivo(true);
		categoria.setCriadoEm(ANTES);
		categoria.setAtualizadoEm(ANTES);
		when(repository.findById(7L)).thenReturn(Optional.of(categoria));
		return categoria;
	}

	@Test
	void cadastroGravaAtivoComNomeSemEspacosSobrando() {
		Categoria categoria = service.cadastrar(formulario("  Massas  "));

		assertThat(categoria.getNome()).isEqualTo("Massas");
		assertThat(categoria.isAtivo()).isTrue();
		assertThat(categoria.getCriadoEm()).isEqualTo(AGORA);
		assertThat(categoria.getAtualizadoEm()).isEqualTo(AGORA);
		verify(repository).save(categoria);
	}

	@Test
	void cadastroComNomeRepetidoERecusado() {
		when(repository.existsByNomeIgnoreCase("Massas")).thenReturn(true);

		assertThatThrownBy(() -> service.cadastrar(formulario(" Massas ")))
				.isInstanceOf(NomeEmUsoException.class);

		verify(repository, never()).save(any());
	}

	@Test
	void edicaoTrocaONomeEPreservaIdEDataDeCriacao() {
		gravado("Nome antigo");

		Categoria categoria = service.editar(7L, formulario("Massas"));

		assertThat(categoria.getId()).isEqualTo(7L);
		assertThat(categoria.getNome()).isEqualTo("Massas");
		assertThat(categoria.getCriadoEm()).isEqualTo(ANTES);
		assertThat(categoria.getAtualizadoEm()).isEqualTo(AGORA);
	}

	@Test
	void edicaoParaONomeDeOutroRegistroERecusada() {
		gravado("Nome antigo");
		when(repository.existsByNomeIgnoreCaseAndIdNot("Massas", 7L)).thenReturn(true);

		assertThatThrownBy(() -> service.editar(7L, formulario("Massas")))
				.isInstanceOf(NomeEmUsoException.class);

		verify(repository, never()).save(any());
	}

	@Test
	void edicaoNaoAlteraASituacao() {
		gravado("Nome antigo").setAtivo(false);

		Categoria categoria = service.editar(7L, formulario("Massas"));

		assertThat(categoria.isAtivo()).isFalse();
	}

	@Test
	void inativarEReativarNaoApagamORegistro() {
		gravado("Massas");

		assertThat(service.alterarSituacao(7L, false).isAtivo()).isFalse();
		assertThat(service.alterarSituacao(7L, true).isAtivo()).isTrue();

		verify(repository, never()).delete(any());
		verify(repository, never()).deleteById(any());
	}

	@Test
	void idInexistenteRespondeRegistroNaoEncontrado() {
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.buscar(99L)).isInstanceOf(RegistroNaoEncontradoException.class);
		assertThatThrownBy(() -> service.editar(99L, formulario("Massas")))
				.isInstanceOf(RegistroNaoEncontradoException.class);
		assertThatThrownBy(() -> service.alterarSituacao(99L, false))
				.isInstanceOf(RegistroNaoEncontradoException.class);
	}
}
