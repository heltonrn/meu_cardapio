package volvet.meu_cardapio.unidade;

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
 * Regras de negócio do cadastro de unidades de medida.
 *
 * - O nome é obrigatório e não pode se repetir. "Xícara", "XÍCARA"
 * e "  Xícara  " são o mesmo nome: espaços sobrando são removidos e a
 * comparação ignora maiúsculas e minúsculas.
 * - Não existe exclusão: o registro é inativado e pode ser reativado.
 * - Editar o nome preserva o id, e com ele todos os vínculos já existentes.
 */
@Service
public class UnidadeMedidaService {

	private final UnidadeMedidaRepository repository;
	private final UnidadeMedidaMapper mapper;
	private final Clock clock;

	public UnidadeMedidaService(UnidadeMedidaRepository repository, UnidadeMedidaMapper mapper, Clock clock) {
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
	public Page<UnidadeMedida> listar(String busca, int pagina) {
		String trecho = TextoNormalizado.espacos(busca);
		return Paginacao.dentroDoLimite(buscarPagina(trecho, pagina), numero -> buscarPagina(trecho, numero));
	}

	private Page<UnidadeMedida> buscarPagina(String trecho, int pagina) {
		Pageable paginacao = PageRequest.of(Math.max(pagina, 0), Paginacao.TAMANHO_PAGINA, Sort.by("nome"));
		return repository.findByNomeContainingIgnoreCase(trecho, paginacao);
	}

	/** @throws RegistroNaoEncontradoException se o id não existir */
	@Transactional(readOnly = true)
	public UnidadeMedida buscar(Long id) {
		return repository.findById(id)
				.orElseThrow(() -> new RegistroNaoEncontradoException("Unidade de medida não encontrada."));
	}

	@Transactional(readOnly = true)
	public UnidadeMedidaFormulario formularioDe(Long id) {
		return mapper.paraFormulario(buscar(id));
	}

	/** @throws NomeEmUsoException se já houver uma unidade de medida com o mesmo nome */
	@Transactional
	public UnidadeMedida cadastrar(UnidadeMedidaFormulario formulario) {
		String nome = TextoNormalizado.espacos(formulario.getNome());
		if (repository.existsByNomeIgnoreCase(nome)) {
			throw nomeEmUso();
		}

		LocalDateTime agora = LocalDateTime.now(clock);
		UnidadeMedida unidadeMedida = mapper.paraEntidade(formulario);
		unidadeMedida.setNome(nome);
		unidadeMedida.setAbreviacao(TextoNormalizado.espacos(unidadeMedida.getAbreviacao()));
		unidadeMedida.setAtivo(true);
		unidadeMedida.setCriadoEm(agora);
		unidadeMedida.setAtualizadoEm(agora);
		return repository.save(unidadeMedida);
	}

	/**
	 * @throws RegistroNaoEncontradoException se o id não existir
	 * @throws NomeEmUsoException             se outra unidade de medida já usar o nome
	 */
	@Transactional
	public UnidadeMedida editar(Long id, UnidadeMedidaFormulario formulario) {
		UnidadeMedida unidadeMedida = buscar(id);
		String nome = TextoNormalizado.espacos(formulario.getNome());
		if (repository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
			throw nomeEmUso();
		}

		mapper.atualizar(formulario, unidadeMedida);
		unidadeMedida.setNome(nome);
		unidadeMedida.setAbreviacao(TextoNormalizado.espacos(unidadeMedida.getAbreviacao()));
		unidadeMedida.setAtualizadoEm(LocalDateTime.now(clock));
		return repository.save(unidadeMedida);
	}

	/** Inativa (ativo = false) ou reativa (ativo = true). Nada é apagado. */
	@Transactional
	public UnidadeMedida alterarSituacao(Long id, boolean ativo) {
		UnidadeMedida unidadeMedida = buscar(id);
		unidadeMedida.setAtivo(ativo);
		unidadeMedida.setAtualizadoEm(LocalDateTime.now(clock));
		return repository.save(unidadeMedida);
	}

	private static NomeEmUsoException nomeEmUso() {
		return new NomeEmUsoException("Já existe uma unidade de medida com este nome.");
	}
}
