package volvet.meu_cardapio.ingrediente;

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
 * Regras de negócio do cadastro de ingredientes.
 *
 * - O nome é obrigatório e não pode se repetir. "Farinha de trigo", "FARINHA DE TRIGO"
 * e "  Farinha de trigo  " são o mesmo nome: espaços sobrando são removidos e a
 * comparação ignora maiúsculas e minúsculas.
 * - Não existe exclusão: o registro é inativado e pode ser reativado.
 * - Editar o nome preserva o id, e com ele todos os vínculos já existentes.
 */
@Service
public class IngredienteService {

	private final IngredienteRepository repository;
	private final IngredienteMapper mapper;
	private final Clock clock;

	public IngredienteService(IngredienteRepository repository, IngredienteMapper mapper, Clock clock) {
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
	public Page<Ingrediente> listar(String busca, int pagina) {
		String trecho = TextoNormalizado.espacos(busca);
		return Paginacao.dentroDoLimite(buscarPagina(trecho, pagina), numero -> buscarPagina(trecho, numero));
	}

	private Page<Ingrediente> buscarPagina(String trecho, int pagina) {
		Pageable paginacao = PageRequest.of(Math.max(pagina, 0), Paginacao.TAMANHO_PAGINA, Sort.by("nome"));
		return repository.findByNomeContainingIgnoreCase(trecho, paginacao);
	}

	/** @throws RegistroNaoEncontradoException se o id não existir */
	@Transactional(readOnly = true)
	public Ingrediente buscar(Long id) {
		return repository.findById(id)
				.orElseThrow(() -> new RegistroNaoEncontradoException("Ingrediente não encontrado."));
	}

	@Transactional(readOnly = true)
	public IngredienteFormulario formularioDe(Long id) {
		return mapper.paraFormulario(buscar(id));
	}

	/** @throws NomeEmUsoException se já houver um ingrediente com o mesmo nome */
	@Transactional
	public Ingrediente cadastrar(IngredienteFormulario formulario) {
		String nome = TextoNormalizado.espacos(formulario.getNome());
		if (repository.existsByNomeIgnoreCase(nome)) {
			throw nomeEmUso();
		}

		LocalDateTime agora = LocalDateTime.now(clock);
		Ingrediente ingrediente = mapper.paraEntidade(formulario);
		ingrediente.setNome(nome);
		ingrediente.setDescricao(TextoNormalizado.opcional(ingrediente.getDescricao()));
		ingrediente.setAtivo(true);
		ingrediente.setCriadoEm(agora);
		ingrediente.setAtualizadoEm(agora);
		return repository.save(ingrediente);
	}

	/**
	 * @throws RegistroNaoEncontradoException se o id não existir
	 * @throws NomeEmUsoException             se outro ingrediente já usar o nome
	 */
	@Transactional
	public Ingrediente editar(Long id, IngredienteFormulario formulario) {
		Ingrediente ingrediente = buscar(id);
		String nome = TextoNormalizado.espacos(formulario.getNome());
		if (repository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
			throw nomeEmUso();
		}

		mapper.atualizar(formulario, ingrediente);
		ingrediente.setNome(nome);
		ingrediente.setDescricao(TextoNormalizado.opcional(ingrediente.getDescricao()));
		ingrediente.setAtualizadoEm(LocalDateTime.now(clock));
		return repository.save(ingrediente);
	}

	/** Inativa (ativo = false) ou reativa (ativo = true). Nada é apagado. */
	@Transactional
	public Ingrediente alterarSituacao(Long id, boolean ativo) {
		Ingrediente ingrediente = buscar(id);
		ingrediente.setAtivo(ativo);
		ingrediente.setAtualizadoEm(LocalDateTime.now(clock));
		return repository.save(ingrediente);
	}

	private static NomeEmUsoException nomeEmUso() {
		return new NomeEmUsoException("Já existe um ingrediente com este nome.");
	}
}
