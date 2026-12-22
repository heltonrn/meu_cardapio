package volvet.meu_cardapio.caracteristica;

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
 * Regras de negócio de características alimentares. Teste de unidade: repositório
 * simulado, mapeador (MapStruct) de verdade e relógio parado.
 */
class CaracteristicaAlimentarServiceTest {

	private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"),
			ZoneId.of("America/Sao_Paulo"));
	private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 22, 12, 0);
	private static final LocalDateTime ANTES = LocalDateTime.of(2026, 1, 10, 8, 0);

	private CaracteristicaAlimentarRepository repository;
	private CaracteristicaAlimentarService service;

	@BeforeEach
	void preparar() {
		repository = mock(CaracteristicaAlimentarRepository.class);
		service = new CaracteristicaAlimentarService(repository, Mappers.getMapper(CaracteristicaAlimentarMapper.class), RELOGIO);
		when(repository.save(any(CaracteristicaAlimentar.class))).then(returnsFirstArg());
	}

	private static CaracteristicaAlimentarFormulario formulario(String nome) {
		CaracteristicaAlimentarFormulario formulario = new CaracteristicaAlimentarFormulario();
		formulario.setNome(nome);
		return formulario;
	}

	/** Um registro como se já estivesse gravado, com id 7. */
	private CaracteristicaAlimentar gravado(String nome) {
		CaracteristicaAlimentar caracteristicaAlimentar = new CaracteristicaAlimentar();
		caracteristicaAlimentar.setId(7L);
		caracteristicaAlimentar.setNome(nome);
		caracteristicaAlimentar.setAtivo(true);
		caracteristicaAlimentar.setCriadoEm(ANTES);
		caracteristicaAlimentar.setAtualizadoEm(ANTES);
		when(repository.findById(7L)).thenReturn(Optional.of(caracteristicaAlimentar));
		return caracteristicaAlimentar;
	}

	@Test
	void cadastroGravaAtivoComNomeSemEspacosSobrando() {
		CaracteristicaAlimentar caracteristicaAlimentar = service.cadastrar(formulario("  Vegetariana  "));

		assertThat(caracteristicaAlimentar.getNome()).isEqualTo("Vegetariana");
		assertThat(caracteristicaAlimentar.isAtivo()).isTrue();
		assertThat(caracteristicaAlimentar.getCriadoEm()).isEqualTo(AGORA);
		assertThat(caracteristicaAlimentar.getAtualizadoEm()).isEqualTo(AGORA);
		verify(repository).save(caracteristicaAlimentar);
	}

	@Test
	void cadastroComNomeRepetidoERecusado() {
		when(repository.existsByNomeIgnoreCase("Vegetariana")).thenReturn(true);

		assertThatThrownBy(() -> service.cadastrar(formulario(" Vegetariana ")))
				.isInstanceOf(NomeEmUsoException.class);

		verify(repository, never()).save(any());
	}

	@Test
	void edicaoTrocaONomeEPreservaIdEDataDeCriacao() {
		gravado("Nome antigo");

		CaracteristicaAlimentar caracteristicaAlimentar = service.editar(7L, formulario("Vegetariana"));

		assertThat(caracteristicaAlimentar.getId()).isEqualTo(7L);
		assertThat(caracteristicaAlimentar.getNome()).isEqualTo("Vegetariana");
		assertThat(caracteristicaAlimentar.getCriadoEm()).isEqualTo(ANTES);
		assertThat(caracteristicaAlimentar.getAtualizadoEm()).isEqualTo(AGORA);
	}

	@Test
	void edicaoParaONomeDeOutroRegistroERecusada() {
		gravado("Nome antigo");
		when(repository.existsByNomeIgnoreCaseAndIdNot("Vegetariana", 7L)).thenReturn(true);

		assertThatThrownBy(() -> service.editar(7L, formulario("Vegetariana")))
				.isInstanceOf(NomeEmUsoException.class);

		verify(repository, never()).save(any());
	}

	@Test
	void edicaoNaoAlteraASituacao() {
		gravado("Nome antigo").setAtivo(false);

		CaracteristicaAlimentar caracteristicaAlimentar = service.editar(7L, formulario("Vegetariana"));

		assertThat(caracteristicaAlimentar.isAtivo()).isFalse();
	}

	@Test
	void inativarEReativarNaoApagamORegistro() {
		gravado("Vegetariana");

		assertThat(service.alterarSituacao(7L, false).isAtivo()).isFalse();
		assertThat(service.alterarSituacao(7L, true).isAtivo()).isTrue();

		verify(repository, never()).delete(any());
		verify(repository, never()).deleteById(any());
	}

	@Test
	void idInexistenteRespondeRegistroNaoEncontrado() {
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.buscar(99L)).isInstanceOf(RegistroNaoEncontradoException.class);
		assertThatThrownBy(() -> service.editar(99L, formulario("Vegetariana")))
				.isInstanceOf(RegistroNaoEncontradoException.class);
		assertThatThrownBy(() -> service.alterarSituacao(99L, false))
				.isInstanceOf(RegistroNaoEncontradoException.class);
	}
}
