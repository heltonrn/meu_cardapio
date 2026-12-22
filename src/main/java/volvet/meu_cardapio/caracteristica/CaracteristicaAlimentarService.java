package volvet.meu_cardapio.caracteristica;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import volvet.meu_cardapio.compartilhado.TextoNormalizado;
import volvet.meu_cardapio.compartilhado.excecao.NomeEmUsoException;
import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;
import volvet.meu_cardapio.compartilhado.web.Paginacao;

/**
 * Regras de negócio do cadastro de características alimentares.
 *
 * - O nome é obrigatório e não pode se repetir. "Vegetariana", "VEGETARIANA"
 * e "  Vegetariana  " são o mesmo nome: espaços sobrando são removidos e a
 * comparação ignora maiúsculas e minúsculas.
 * - Não existe exclusão: o registro é inativado e pode ser reativado.
 * - Editar o nome preserva o id, e com ele todos os vínculos já existentes.
 */
@Service
public class CaracteristicaAlimentarService {

	private final CaracteristicaAlimentarRepository repository;
	private final CaracteristicaAlimentarMapper mapper;
	private final Clock clock;

	public CaracteristicaAlimentarService(CaracteristicaAlimentarRepository repository, CaracteristicaAlimentarMapper mapper, Clock clock) {
		this.repository = repository;
		this.mapper = mapper;
		this.clock = clock;
	}

	/**
	 * Lista paginada para a tela do administrador (ativos e inativos), com
	 * {@value Paginacao#TAMANHO_PAGINA} registros por página. Se a página pedida
	 * passar do fim, devolve a última que existe (ver Paginacao).
	 */
	@Transactional(readOnly = true)
	public Page<CaracteristicaAlimentar> listar(String busca, int pagina) {
		String trecho = TextoNormalizado.espacos(busca);
		return Paginacao.dentroDoLimite(buscarPagina(trecho, pagina), numero -> buscarPagina(trecho, numero));
	}

	private Page<CaracteristicaAlimentar> buscarPagina(String trecho, int pagina) {
		Pageable paginacao = PageRequest.of(Math.max(pagina, 0), Paginacao.TAMANHO_PAGINA, Sort.by("nome"));
		return repository.findByNomeContainingIgnoreCase(trecho, paginacao);
	}

	/** @throws RegistroNaoEncontradoException se o id não existir */
	@Transactional(readOnly = true)
	public CaracteristicaAlimentar buscar(Long id) {
		return repository.findById(id)
				.orElseThrow(() -> new RegistroNaoEncontradoException("Característica alimentar não encontrada."));
	}

	@Transactional(readOnly = true)
	public CaracteristicaAlimentarFormulario formularioDe(Long id) {
		return mapper.paraFormulario(buscar(id));
	}

	/** @throws NomeEmUsoException se já houver uma característica alimentar com o mesmo nome */
	@Transactional
	public CaracteristicaAlimentar cadastrar(CaracteristicaAlimentarFormulario formulario) {
		String nome = TextoNormalizado.espacos(formulario.getNome());
		if (repository.existsByNomeIgnoreCase(nome)) {
			throw nomeEmUso();
		}

		LocalDateTime agora = LocalDateTime.now(clock);
		CaracteristicaAlimentar caracteristicaAlimentar = mapper.paraEntidade(formulario);
		caracteristicaAlimentar.setNome(nome);
		caracteristicaAlimentar.setAtivo(true);
		caracteristicaAlimentar.setCriadoEm(agora);
		caracteristicaAlimentar.setAtualizadoEm(agora);
		return repository.save(caracteristicaAlimentar);
	}

	/**
	 * @throws RegistroNaoEncontradoException se o id não existir
	 * @throws NomeEmUsoException             se outra característica alimentar já usar o nome
	 */
	@Transactional
	public CaracteristicaAlimentar editar(Long id, CaracteristicaAlimentarFormulario formulario) {
		CaracteristicaAlimentar caracteristicaAlimentar = buscar(id);
		String nome = TextoNormalizado.espacos(formulario.getNome());
		if (repository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
			throw nomeEmUso();
		}

		mapper.atualizar(formulario, caracteristicaAlimentar);
		caracteristicaAlimentar.setNome(nome);
		caracteristicaAlimentar.setAtualizadoEm(LocalDateTime.now(clock));
		return repository.save(caracteristicaAlimentar);
	}

	/** Inativa (ativo = false) ou reativa (ativo = true). Nada é apagado. */
	@Transactional
	public CaracteristicaAlimentar alterarSituacao(Long id, boolean ativo) {
		CaracteristicaAlimentar caracteristicaAlimentar = buscar(id);
		caracteristicaAlimentar.setAtivo(ativo);
		caracteristicaAlimentar.setAtualizadoEm(LocalDateTime.now(clock));
		return repository.save(caracteristicaAlimentar);
	}

	private static NomeEmUsoException nomeEmUso() {
		return new NomeEmUsoException("Já existe uma característica alimentar com este nome.");
	}
}
