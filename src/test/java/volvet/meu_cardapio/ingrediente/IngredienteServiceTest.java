package volvet.meu_cardapio.ingrediente;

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
 * Regras de negócio de ingredientes. Teste de unidade: repositório
 * simulado, mapeador (MapStruct) de verdade e relógio parado.
 */
class IngredienteServiceTest {

	private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"),
			ZoneId.of("America/Sao_Paulo"));
	private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 22, 12, 0);
	private static final LocalDateTime ANTES = LocalDateTime.of(2026, 1, 10, 8, 0);

	private IngredienteRepository repository;
	private IngredienteService service;

	@BeforeEach
	void preparar() {
		repository = mock(IngredienteRepository.class);
		service = new IngredienteService(repository, Mappers.getMapper(IngredienteMapper.class), RELOGIO);
		when(repository.save(any(Ingrediente.class))).then(returnsFirstArg());
	}

	private static IngredienteFormulario formulario(String nome) {
		IngredienteFormulario formulario = new IngredienteFormulario();
		formulario.setNome(nome);
		formulario.setDescricao("Tipo 1");
		return formulario;
	}

	/** Um registro como se já estivesse gravado, com id 7. */
	private Ingrediente gravado(String nome) {
		Ingrediente ingrediente = new Ingrediente();
		ingrediente.setId(7L);
		ingrediente.setNome(nome);
		ingrediente.setAtivo(true);
		ingrediente.setCriadoEm(ANTES);
		ingrediente.setAtualizadoEm(ANTES);
		when(repository.findById(7L)).thenReturn(Optional.of(ingrediente));
		return ingrediente;
	}

	@Test
	void cadastroGravaAtivoComNomeSemEspacosSobrando() {
		Ingrediente ingrediente = service.cadastrar(formulario("  Farinha   de   trigo  "));

		assertThat(ingrediente.getNome()).isEqualTo("Farinha de trigo");
		assertThat(ingrediente.isAtivo()).isTrue();
		assertThat(ingrediente.getCriadoEm()).isEqualTo(AGORA);
		assertThat(ingrediente.getAtualizadoEm()).isEqualTo(AGORA);
		verify(repository).save(ingrediente);
	}

	@Test
	void cadastroComNomeRepetidoERecusado() {
		when(repository.existsByNomeIgnoreCase("Farinha de trigo")).thenReturn(true);

		assertThatThrownBy(() -> service.cadastrar(formulario(" Farinha de trigo ")))
				.isInstanceOf(NomeEmUsoException.class);

		verify(repository, never()).save(any());
	}

	@Test
	void edicaoTrocaONomeEPreservaIdEDataDeCriacao() {
		gravado("Nome antigo");

		Ingrediente ingrediente = service.editar(7L, formulario("Farinha de trigo"));

		assertThat(ingrediente.getId()).isEqualTo(7L);
		assertThat(ingrediente.getNome()).isEqualTo("Farinha de trigo");
		assertThat(ingrediente.getCriadoEm()).isEqualTo(ANTES);
		assertThat(ingrediente.getAtualizadoEm()).isEqualTo(AGORA);
	}

	@Test
	void edicaoParaONomeDeOutroRegistroERecusada() {
		gravado("Nome antigo");
		when(repository.existsByNomeIgnoreCaseAndIdNot("Farinha de trigo", 7L)).thenReturn(true);

		assertThatThrownBy(() -> service.editar(7L, formulario("Farinha de trigo")))
				.isInstanceOf(NomeEmUsoException.class);

		verify(repository, never()).save(any());
	}

	@Test
	void edicaoNaoAlteraASituacao() {
		gravado("Nome antigo").setAtivo(false);

		Ingrediente ingrediente = service.editar(7L, formulario("Farinha de trigo"));

		assertThat(ingrediente.isAtivo()).isFalse();
	}

	@Test
	void inativarEReativarNaoApagamORegistro() {
		gravado("Farinha de trigo");

		assertThat(service.alterarSituacao(7L, false).isAtivo()).isFalse();
		assertThat(service.alterarSituacao(7L, true).isAtivo()).isTrue();

		verify(repository, never()).delete(any());
		verify(repository, never()).deleteById(any());
	}

	@Test
	void idInexistenteRespondeRegistroNaoEncontrado() {
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.buscar(99L)).isInstanceOf(RegistroNaoEncontradoException.class);
		assertThatThrownBy(() -> service.editar(99L, formulario("Farinha de trigo")))
				.isInstanceOf(RegistroNaoEncontradoException.class);
		assertThatThrownBy(() -> service.alterarSituacao(99L, false))
				.isInstanceOf(RegistroNaoEncontradoException.class);
	}
}
