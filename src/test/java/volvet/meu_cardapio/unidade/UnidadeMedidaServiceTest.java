package volvet.meu_cardapio.unidade;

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
 * Regras de negócio de unidades de medida. Teste de unidade: repositório
 * simulado, mapeador (MapStruct) de verdade e relógio parado.
 */
class UnidadeMedidaServiceTest {

	private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"),
			ZoneId.of("America/Sao_Paulo"));
	private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 22, 12, 0);
	private static final LocalDateTime ANTES = LocalDateTime.of(2026, 1, 10, 8, 0);

	private UnidadeMedidaRepository repository;
	private UnidadeMedidaService service;

	@BeforeEach
	void preparar() {
		repository = mock(UnidadeMedidaRepository.class);
		service = new UnidadeMedidaService(repository, Mappers.getMapper(UnidadeMedidaMapper.class), RELOGIO);
		when(repository.save(any(UnidadeMedida.class))).then(returnsFirstArg());
	}

	private static UnidadeMedidaFormulario formulario(String nome) {
		UnidadeMedidaFormulario formulario = new UnidadeMedidaFormulario();
		formulario.setNome(nome);
		formulario.setAbreviacao("xíc.");
		return formulario;
	}

	/** Um registro como se já estivesse gravado, com id 7. */
	private UnidadeMedida gravado(String nome) {
		UnidadeMedida unidadeMedida = new UnidadeMedida();
		unidadeMedida.setId(7L);
		unidadeMedida.setNome(nome);
		unidadeMedida.setAtivo(true);
		unidadeMedida.setCriadoEm(ANTES);
		unidadeMedida.setAtualizadoEm(ANTES);
		when(repository.findById(7L)).thenReturn(Optional.of(unidadeMedida));
		return unidadeMedida;
	}

	@Test
	void cadastroGravaAtivoComNomeSemEspacosSobrando() {
		UnidadeMedida unidadeMedida = service.cadastrar(formulario("  Xícara  "));

		assertThat(unidadeMedida.getNome()).isEqualTo("Xícara");
		assertThat(unidadeMedida.isAtivo()).isTrue();
		assertThat(unidadeMedida.getCriadoEm()).isEqualTo(AGORA);
		assertThat(unidadeMedida.getAtualizadoEm()).isEqualTo(AGORA);
		verify(repository).save(unidadeMedida);
	}

	@Test
	void cadastroComNomeRepetidoERecusado() {
		when(repository.existsByNomeIgnoreCase("Xícara")).thenReturn(true);

		assertThatThrownBy(() -> service.cadastrar(formulario(" Xícara ")))
				.isInstanceOf(NomeEmUsoException.class);

		verify(repository, never()).save(any());
	}

	@Test
	void edicaoTrocaONomeEPreservaIdEDataDeCriacao() {
		gravado("Nome antigo");

		UnidadeMedida unidadeMedida = service.editar(7L, formulario("Xícara"));

		assertThat(unidadeMedida.getId()).isEqualTo(7L);
		assertThat(unidadeMedida.getNome()).isEqualTo("Xícara");
		assertThat(unidadeMedida.getCriadoEm()).isEqualTo(ANTES);
		assertThat(unidadeMedida.getAtualizadoEm()).isEqualTo(AGORA);
	}

	@Test
	void edicaoParaONomeDeOutroRegistroERecusada() {
		gravado("Nome antigo");
		when(repository.existsByNomeIgnoreCaseAndIdNot("Xícara", 7L)).thenReturn(true);

		assertThatThrownBy(() -> service.editar(7L, formulario("Xícara")))
				.isInstanceOf(NomeEmUsoException.class);

		verify(repository, never()).save(any());
	}

	@Test
	void edicaoNaoAlteraASituacao() {
		gravado("Nome antigo").setAtivo(false);

		UnidadeMedida unidadeMedida = service.editar(7L, formulario("Xícara"));

		assertThat(unidadeMedida.isAtivo()).isFalse();
	}

	@Test
	void inativarEReativarNaoApagamORegistro() {
		gravado("Xícara");

		assertThat(service.alterarSituacao(7L, false).isAtivo()).isFalse();
		assertThat(service.alterarSituacao(7L, true).isAtivo()).isTrue();

		verify(repository, never()).delete(any());
		verify(repository, never()).deleteById(any());
	}

	@Test
	void idInexistenteRespondeRegistroNaoEncontrado() {
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.buscar(99L)).isInstanceOf(RegistroNaoEncontradoException.class);
		assertThatThrownBy(() -> service.editar(99L, formulario("Xícara")))
				.isInstanceOf(RegistroNaoEncontradoException.class);
		assertThatThrownBy(() -> service.alterarSituacao(99L, false))
				.isInstanceOf(RegistroNaoEncontradoException.class);
	}
}
