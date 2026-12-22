package volvet.meu_cardapio.categoria;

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
 * Regras de negócio do cadastro de categorias.
 *
 * - O nome é obrigatório e não pode se repetir. "Massas", "MASSAS"
 * e "  Massas  " são o mesmo nome: espaços sobrando são removidos e a
 * comparação ignora maiúsculas e minúsculas.
 * - Não existe exclusão: o registro é inativado e pode ser reativado.
 * - Editar o nome preserva o id, e com ele todos os vínculos já existentes.
 */
@Service
public class CategoriaService {

	private final CategoriaRepository repository;
	private final CategoriaMapper mapper;
	private final Clock clock;

	public CategoriaService(CategoriaRepository repository, CategoriaMapper mapper, Clock clock) {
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
	public Page<Categoria> listar(String busca, int pagina) {
		String trecho = TextoNormalizado.espacos(busca);
		return Paginacao.dentroDoLimite(buscarPagina(trecho, pagina), numero -> buscarPagina(trecho, numero));
	}

	private Page<Categoria> buscarPagina(String trecho, int pagina) {
		Pageable paginacao = PageRequest.of(Math.max(pagina, 0), Paginacao.TAMANHO_PAGINA, Sort.by("nome"));
		return repository.findByNomeContainingIgnoreCase(trecho, paginacao);
	}

	/** @throws RegistroNaoEncontradoException se o id não existir */
	@Transactional(readOnly = true)
	public Categoria buscar(Long id) {
		return repository.findById(id)
				.orElseThrow(() -> new RegistroNaoEncontradoException("Categoria não encontrada."));
	}

	@Transactional(readOnly = true)
	public CategoriaFormulario formularioDe(Long id) {
		return mapper.paraFormulario(buscar(id));
	}

	/** @throws NomeEmUsoException se já houver uma categoria com o mesmo nome */
	@Transactional
	public Categoria cadastrar(CategoriaFormulario formulario) {
		String nome = TextoNormalizado.espacos(formulario.getNome());
		if (repository.existsByNomeIgnoreCase(nome)) {
			throw nomeEmUso();
		}

		LocalDateTime agora = LocalDateTime.now(clock);
		Categoria categoria = mapper.paraEntidade(formulario);
		categoria.setNome(nome);
		categoria.setIcone(TextoNormalizado.opcional(categoria.getIcone()));
		categoria.setAtivo(true);
		categoria.setCriadoEm(agora);
		categoria.setAtualizadoEm(agora);
		return repository.save(categoria);
	}

	/**
	 * @throws RegistroNaoEncontradoException se o id não existir
	 * @throws NomeEmUsoException             se outra categoria já usar o nome
	 */
	@Transactional
	public Categoria editar(Long id, CategoriaFormulario formulario) {
		Categoria categoria = buscar(id);
		String nome = TextoNormalizado.espacos(formulario.getNome());
		if (repository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
			throw nomeEmUso();
		}

		mapper.atualizar(formulario, categoria);
		categoria.setNome(nome);
		categoria.setIcone(TextoNormalizado.opcional(categoria.getIcone()));
		categoria.setAtualizadoEm(LocalDateTime.now(clock));
		return repository.save(categoria);
	}

	/** Inativa (ativo = false) ou reativa (ativo = true). Nada é apagado. */
	@Transactional
	public Categoria alterarSituacao(Long id, boolean ativo) {
		Categoria categoria = buscar(id);
		categoria.setAtivo(ativo);
		categoria.setAtualizadoEm(LocalDateTime.now(clock));
		return repository.save(categoria);
	}

	private static NomeEmUsoException nomeEmUso() {
		return new NomeEmUsoException("Já existe uma categoria com este nome.");
	}
}
