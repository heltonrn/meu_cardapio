package volvet.meu_cardapio.ocasiao;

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
 * Regras de negócio de ocasiões. Teste de unidade: repositório
 * simulado, mapeador (MapStruct) de verdade e relógio parado.
 */
class OcasiaoServiceTest {

	private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"),
			ZoneId.of("America/Sao_Paulo"));
	private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 22, 12, 0);
	private static final LocalDateTime ANTES = LocalDateTime.of(2026, 1, 10, 8, 0);

	private OcasiaoRepository repository;
	private OcasiaoService service;

	@BeforeEach
	void preparar() {
		repository = mock(OcasiaoRepository.class);
		service = new OcasiaoService(repository, Mappers.getMapper(OcasiaoMapper.class), RELOGIO);
		when(repository.save(any(Ocasiao.class))).then(returnsFirstArg());
	}

	private static OcasiaoFormulario formulario(String nome) {
		OcasiaoFormulario formulario = new OcasiaoFormulario();
		formulario.setNome(nome);
		formulario.setOrdem(1);
		return formulario;
	}

	/** Um registro como se já estivesse gravado, com id 7. */
	private Ocasiao gravado(String nome) {
		Ocasiao ocasiao = new Ocasiao();
		ocasiao.setId(7L);
		ocasiao.setNome(nome);
		ocasiao.setAtivo(true);
		ocasiao.setCriadoEm(ANTES);
		ocasiao.setAtualizadoEm(ANTES);
		when(repository.findById(7L)).thenReturn(Optional.of(ocasiao));
		return ocasiao;
	}

	@Test
	void cadastroGravaAtivoComNomeSemEspacosSobrando() {
		Ocasiao ocasiao = service.cadastrar(formulario("  Almoço  "));

		assertThat(ocasiao.getNome()).isEqualTo("Almoço");
		assertThat(ocasiao.isAtivo()).isTrue();
		assertThat(ocasiao.getCriadoEm()).isEqualTo(AGORA);
		assertThat(ocasiao.getAtualizadoEm()).isEqualTo(AGORA);
		verify(repository).save(ocasiao);
	}

	@Test
	void cadastroComNomeRepetidoERecusado() {
		when(repository.existsByNomeIgnoreCase("Almoço")).thenReturn(true);

		assertThatThrownBy(() -> service.cadastrar(formulario(" Almoço ")))
				.isInstanceOf(NomeEmUsoException.class);

		verify(repository, never()).save(any());
	}

	@Test
	void edicaoTrocaONomeEPreservaIdEDataDeCriacao() {
		gravado("Nome antigo");

		Ocasiao ocasiao = service.editar(7L, formulario("Almoço"));

		assertThat(ocasiao.getId()).isEqualTo(7L);
		assertThat(ocasiao.getNome()).isEqualTo("Almoço");
		assertThat(ocasiao.getCriadoEm()).isEqualTo(ANTES);
		assertThat(ocasiao.getAtualizadoEm()).isEqualTo(AGORA);
	}

	@Test
	void edicaoParaONomeDeOutroRegistroERecusada() {
		gravado("Nome antigo");
		when(repository.existsByNomeIgnoreCaseAndIdNot("Almoço", 7L)).thenReturn(true);

		assertThatThrownBy(() -> service.editar(7L, formulario("Almoço")))
				.isInstanceOf(NomeEmUsoException.class);

		verify(repository, never()).save(any());
	}

	@Test
	void edicaoNaoAlteraASituacao() {
		gravado("Nome antigo").setAtivo(false);

		Ocasiao ocasiao = service.editar(7L, formulario("Almoço"));

		assertThat(ocasiao.isAtivo()).isFalse();
	}

	@Test
	void inativarEReativarNaoApagamORegistro() {
		gravado("Almoço");

		assertThat(service.alterarSituacao(7L, false).isAtivo()).isFalse();
		assertThat(service.alterarSituacao(7L, true).isAtivo()).isTrue();

		verify(repository, never()).delete(any());
		verify(repository, never()).deleteById(any());
	}

	@Test
	void idInexistenteRespondeRegistroNaoEncontrado() {
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.buscar(99L)).isInstanceOf(RegistroNaoEncontradoException.class);
		assertThatThrownBy(() -> service.editar(99L, formulario("Almoço")))
				.isInstanceOf(RegistroNaoEncontradoException.class);
		assertThatThrownBy(() -> service.alterarSituacao(99L, false))
				.isInstanceOf(RegistroNaoEncontradoException.class);
	}
}
