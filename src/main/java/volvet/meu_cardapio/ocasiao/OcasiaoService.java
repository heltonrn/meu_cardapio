package volvet.meu_cardapio.ocasiao;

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
 * Regras de negócio do cadastro de ocasiões.
 *
 * - O nome é obrigatório e não pode se repetir. "Almoço", "ALMOÇO"
 * e "  Almoço  " são o mesmo nome: espaços sobrando são removidos e a
 * comparação ignora maiúsculas e minúsculas.
 * - Não existe exclusão: o registro é inativado e pode ser reativado.
 * - Editar o nome preserva o id, e com ele todos os vínculos já existentes.
 */
@Service
public class OcasiaoService {

	private final OcasiaoRepository repository;
	private final OcasiaoMapper mapper;
	private final Clock clock;

	public OcasiaoService(OcasiaoRepository repository, OcasiaoMapper mapper, Clock clock) {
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
	public Page<Ocasiao> listar(String busca, int pagina) {
		String trecho = TextoNormalizado.espacos(busca);
		return Paginacao.dentroDoLimite(buscarPagina(trecho, pagina), numero -> buscarPagina(trecho, numero));
	}

	private Page<Ocasiao> buscarPagina(String trecho, int pagina) {
		Pageable paginacao = PageRequest.of(Math.max(pagina, 0), Paginacao.TAMANHO_PAGINA, Sort.by("ordem", "nome"));
		return repository.findByNomeContainingIgnoreCase(trecho, paginacao);
	}

	/** @throws RegistroNaoEncontradoException se o id não existir */
	@Transactional(readOnly = true)
	public Ocasiao buscar(Long id) {
		return repository.findById(id)
				.orElseThrow(() -> new RegistroNaoEncontradoException("Ocasião não encontrada."));
	}

	@Transactional(readOnly = true)
	public OcasiaoFormulario formularioDe(Long id) {
		return mapper.paraFormulario(buscar(id));
	}

	/** @throws NomeEmUsoException se já houver uma ocasião com o mesmo nome */
	@Transactional
	public Ocasiao cadastrar(OcasiaoFormulario formulario) {
		String nome = TextoNormalizado.espacos(formulario.getNome());
		if (repository.existsByNomeIgnoreCase(nome)) {
			throw nomeEmUso();
		}

		LocalDateTime agora = LocalDateTime.now(clock);
		Ocasiao ocasiao = mapper.paraEntidade(formulario);
		ocasiao.setNome(nome);
		ocasiao.setAtivo(true);
		ocasiao.setCriadoEm(agora);
		ocasiao.setAtualizadoEm(agora);
		return repository.save(ocasiao);
	}

	/**
	 * @throws RegistroNaoEncontradoException se o id não existir
	 * @throws NomeEmUsoException             se outra ocasião já usar o nome
	 */
	@Transactional
	public Ocasiao editar(Long id, OcasiaoFormulario formulario) {
		Ocasiao ocasiao = buscar(id);
		String nome = TextoNormalizado.espacos(formulario.getNome());
		if (repository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
			throw nomeEmUso();
		}

		mapper.atualizar(formulario, ocasiao);
		ocasiao.setNome(nome);
		ocasiao.setAtualizadoEm(LocalDateTime.now(clock));
		return repository.save(ocasiao);
	}

	/** Inativa (ativo = false) ou reativa (ativo = true). Nada é apagado. */
	@Transactional
	public Ocasiao alterarSituacao(Long id, boolean ativo) {
		Ocasiao ocasiao = buscar(id);
		ocasiao.setAtivo(ativo);
		ocasiao.setAtualizadoEm(LocalDateTime.now(clock));
		return repository.save(ocasiao);
	}

	private static NomeEmUsoException nomeEmUso() {
		return new NomeEmUsoException("Já existe uma ocasião com este nome.");
	}
}
