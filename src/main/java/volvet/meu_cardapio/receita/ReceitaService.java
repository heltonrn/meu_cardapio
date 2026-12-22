package volvet.meu_cardapio.receita;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentar;
import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentarRepository;
import volvet.meu_cardapio.categoria.Categoria;
import volvet.meu_cardapio.categoria.CategoriaRepository;
import volvet.meu_cardapio.compartilhado.TextoNormalizado;
import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;
import volvet.meu_cardapio.compartilhado.excecao.RegraDeNegocioException;
import volvet.meu_cardapio.compartilhado.web.Paginacao;
import volvet.meu_cardapio.ingrediente.Ingrediente;
import volvet.meu_cardapio.ingrediente.IngredienteRepository;
import volvet.meu_cardapio.ocasiao.Ocasiao;
import volvet.meu_cardapio.ocasiao.OcasiaoRepository;
import volvet.meu_cardapio.unidade.UnidadeMedida;
import volvet.meu_cardapio.unidade.UnidadeMedidaRepository;
import volvet.meu_cardapio.usuario.Usuario;
import volvet.meu_cardapio.usuario.UsuarioRepository;

/**
 * Regras de negócio das receitas.
 *
 * Quem pode o quê:
 * - qualquer usuário logado publica receitas e vê as receitas publicadas;
 * - só o autor edita e exclui a própria receita;
 * - só o administrador oculta e reexibe (moderação). Uma receita oculta só é
 * vista pelo autor e pelos administradores.
 *
 * Regras da receita:
 * - tem uma categoria, pelo menos uma ocasião e pelo menos um ingrediente;
 * - quantidade e unidade andam juntas (as duas vazias = "a gosto");
 * - um ingrediente não se repete na mesma receita;
 * - só registros ATIVOS podem ser escolhidos. Exceção: o que a receita já
 * usava continua valendo na edição, mesmo que tenha sido inativado depois.
 */
@Service
public class ReceitaService {

	private final ReceitaRepository receitaRepository;
	private final ReceitaMapper receitaMapper;
	private final UsuarioRepository usuarioRepository;
	private final CategoriaRepository categoriaRepository;
	private final CaracteristicaAlimentarRepository caracteristicaRepository;
	private final OcasiaoRepository ocasiaoRepository;
	private final IngredienteRepository ingredienteRepository;
	private final UnidadeMedidaRepository unidadeRepository;
	private final Clock clock;

	public ReceitaService(ReceitaRepository receitaRepository, ReceitaMapper receitaMapper,
			UsuarioRepository usuarioRepository, CategoriaRepository categoriaRepository,
			CaracteristicaAlimentarRepository caracteristicaRepository, OcasiaoRepository ocasiaoRepository,
			IngredienteRepository ingredienteRepository, UnidadeMedidaRepository unidadeRepository, Clock clock) {
		this.receitaRepository = receitaRepository;
		this.receitaMapper = receitaMapper;
		this.usuarioRepository = usuarioRepository;
		this.categoriaRepository = categoriaRepository;
		this.caracteristicaRepository = caracteristicaRepository;
		this.ocasiaoRepository = ocasiaoRepository;
		this.ingredienteRepository = ingredienteRepository;
		this.unidadeRepository = unidadeRepository;
		this.clock = clock;
	}

	// ------------------------------------------------------------------ consultas

	/**
	 * A receita pronta para a tela de detalhe.
	 *
	 * @throws RegistroNaoEncontradoException se não existir ou se estiver oculta
	 *                                        e quem pede não for o autor nem
	 *                                        administrador (para quem não pode
	 *                                        ver, é como se não existisse)
	 */
	@Transactional(readOnly = true)
	public ReceitaDetalhe detalhar(Long id, Long usuarioId, boolean administrador) {
		Receita receita = buscar(id);
		boolean doAutor = receita.getAutor().getId().equals(usuarioId);
		if (receita.isOculta() && !doAutor && !administrador) {
			throw naoEncontrada();
		}

		return ReceitaDetalhe.builder()
				.id(receita.getId())
				.titulo(receita.getTitulo())
				.descricao(receita.getDescricao())
				.modoPreparo(receita.getModoPreparo())
				.tempoPreparoMinutos(receita.getTempoPreparoMinutos())
				.dificuldade(receita.getDificuldade().getRotulo())
				.rendimentoPorcoes(receita.getRendimentoPorcoes())
				.categoria(nomeComIcone(receita.getCategoria()))
				.autorId(receita.getAutor().getId())
				.autor(receita.getAutor().getNome())
				.publicadaEm(receita.getPublicadaEm())
				.oculta(receita.isOculta())
				.caracteristicas(receita.getCaracteristicas().stream().map(CaracteristicaAlimentar::getNome).sorted()
						.toList())
				.ocasioes(receita.getOcasioes().stream().sorted(Comparator.comparing(Ocasiao::getOrdem))
						.map(Ocasiao::getNome).toList())
				.ingredientes(receita.getIngredientes().stream().map(ReceitaIngrediente::descrever).toList())
				.doAutor(doAutor)
				.paraModerador(administrador)
				.build();
	}

	/** "Minhas receitas": publicadas e ocultas, da mais recente para a mais antiga. */
	@Transactional(readOnly = true)
	public Page<ReceitaResumo> minhas(Long autorId, int pagina) {
		return Paginacao
				.dentroDoLimite(buscarDoAutorPaginado(autorId, pagina),
						numero -> buscarDoAutorPaginado(autorId, numero))
				.map(ReceitaResumo::de);
	}

	/** Todas as receitas, para a moderação (só administradores chegam aqui). */
	@Transactional(readOnly = true)
	public Page<ReceitaResumo> todas(int pagina) {
		return Paginacao.dentroDoLimite(buscarTodasPaginado(pagina), this::buscarTodasPaginado)
				.map(ReceitaResumo::de);
	}

	/**
	 * O formulário preenchido com a receita, para a tela de edição.
	 *
	 * @throws AccessDeniedException se quem pede não for o autor
	 */
	@Transactional(readOnly = true)
	public ReceitaFormulario formularioDe(Long id, Long usuarioId) {
		return receitaMapper.paraFormulario(buscarDoAutor(id, usuarioId));
	}

	/**
	 * As opções das listas de escolha do formulário.
	 *
	 * @param receitaId a receita em edição, ou null para uma receita nova
	 */
	@Transactional(readOnly = true)
	public OpcoesReceita opcoes(Long receitaId) {
		List<Categoria> categorias = new ArrayList<>(categoriaRepository.findByAtivoTrueOrderByNomeAsc());
		List<CaracteristicaAlimentar> caracteristicas = new ArrayList<>(
				caracteristicaRepository.findByAtivoTrueOrderByNomeAsc());
		List<Ocasiao> ocasioes = new ArrayList<>(ocasiaoRepository.findByAtivoTrueOrderByOrdemAscNomeAsc());
		List<Ingrediente> ingredientes = new ArrayList<>(ingredienteRepository.findByAtivoTrueOrderByNomeAsc());
		List<UnidadeMedida> unidades = new ArrayList<>(unidadeRepository.findByAtivoTrueOrderByNomeAsc());

		// Na edição, o que a receita já usa continua aparecendo, mesmo inativo.
		if (receitaId != null) {
			Receita receita = buscar(receitaId);
			if (!receita.getCategoria().isAtivo()) {
				categorias.add(receita.getCategoria());
			}
			receita.getCaracteristicas().stream().filter(c -> !c.isAtivo()).forEach(caracteristicas::add);
			receita.getOcasioes().stream().filter(o -> !o.isAtivo()).forEach(ocasioes::add);
			for (ReceitaIngrediente item : receita.getIngredientes()) {
				if (!item.getIngrediente().isAtivo()) {
					ingredientes.add(item.getIngrediente());
				}
				if (item.getUnidadeMedida() != null && !item.getUnidadeMedida().isAtivo()
						&& !unidades.contains(item.getUnidadeMedida())) {
					unidades.add(item.getUnidadeMedida());
				}
			}
		}
		return new OpcoesReceita(categorias, caracteristicas, ocasioes, ingredientes, unidades);
	}

	// ------------------------------------------------------------------ alterações

	/**
	 * Publica uma receita nova. O autor é sempre o usuário logado.
	 *
	 * @throws RegraDeNegocioException se alguma regra da receita não for atendida
	 */
	@Transactional
	public Receita publicar(ReceitaFormulario formulario, Long autorId) {
		Usuario autor = usuarioRepository.findById(autorId)
				.orElseThrow(() -> new RegistroNaoEncontradoException("Usuário não encontrado."));
		LocalDateTime agora = LocalDateTime.now(clock);

		Receita receita = new Receita();
		receita.setAutor(autor);
		receita.setSituacao(SituacaoReceita.PUBLICADA);
		receita.setPublicadaEm(agora);
		receita.setCriadoEm(agora);
		receita.setAtualizadoEm(agora);
		preencher(receita, formulario);
		return receitaRepository.save(receita);
	}

	/**
	 * @throws AccessDeniedException   se quem pede não for o autor
	 * @throws RegraDeNegocioException se alguma regra da receita não for atendida
	 */
	@Transactional
	public Receita editar(Long id, ReceitaFormulario formulario, Long usuarioId) {
		Receita receita = buscarDoAutor(id, usuarioId);
		preencher(receita, formulario);
		receita.setAtualizadoEm(LocalDateTime.now(clock));
		return receitaRepository.save(receita);
	}

	/**
	 * Apaga a receita de verdade (os itens e as ligações somem junto).
	 *
	 * @throws AccessDeniedException se quem pede não for o autor
	 */
	@Transactional
	public void excluir(Long id, Long usuarioId) {
		receitaRepository.delete(buscarDoAutor(id, usuarioId));
	}

	/** Moderação: oculta ou reexibe. Só administradores chegam aqui (/admin/**). */
	@Transactional
	public Receita alterarSituacao(Long id, SituacaoReceita situacao) {
		Receita receita = buscar(id);
		receita.setSituacao(situacao);
		receita.setAtualizadoEm(LocalDateTime.now(clock));
		return receitaRepository.save(receita);
	}

	// ------------------------------------------------------------------ regras da receita

	/**
	 * Aplica o formulário à receita (nova ou existente), conferindo todas as
	 * regras. Se alguma falhar, lança a exceção antes de alterar a lista de
	 * ingredientes.
	 */
	private void preencher(Receita receita, ReceitaFormulario formulario) {
		Categoria categoria = categoriaEscolhida(receita, formulario.getCategoriaId());
		Set<CaracteristicaAlimentar> caracteristicas = caracteristicasEscolhidas(receita,
				formulario.getCaracteristicaIds());
		Set<Ocasiao> ocasioes = ocasioesEscolhidas(receita, formulario.getOcasiaoIds());
		List<ReceitaIngrediente> itens = itensEscolhidos(receita, formulario.getItens());

		receitaMapper.copiarCamposSimples(formulario, receita);
		receita.setTitulo(TextoNormalizado.espacos(formulario.getTitulo()));
		receita.setDescricao(TextoNormalizado.opcional(formulario.getDescricao()));
		// O modo de preparo mantém as quebras de linha: só as pontas são limpas.
		receita.setModoPreparo(formulario.getModoPreparo().strip());
		receita.setCategoria(categoria);
		receita.setCaracteristicas(caracteristicas);
		receita.setOcasioes(ocasioes);

		// Troca a lista de ingredientes. Em uma edição, os itens antigos precisam
		// ser apagados no banco ANTES de os novos entrarem: sem o flush, o
		// Hibernate faria os INSERTs primeiro, e um ingrediente que continua na
		// receita bateria na restrição "um ingrediente por receita".
		if (!receita.getIngredientes().isEmpty()) {
			receita.getIngredientes().clear();
			receitaRepository.flush();
		}
		receita.getIngredientes().addAll(itens);
	}

	private Categoria categoriaEscolhida(Receita receita, Long categoriaId) {
		if (categoriaId == null) {
			throw new RegraDeNegocioException("Escolha a categoria.");
		}
		Categoria categoria = categoriaRepository.findById(categoriaId)
				.orElseThrow(() -> new RegraDeNegocioException("A categoria escolhida não existe."));
		boolean jaEraADaReceita = receita.getCategoria() != null && receita.getCategoria().getId().equals(categoriaId);
		if (!categoria.isAtivo() && !jaEraADaReceita) {
			throw new RegraDeNegocioException("A categoria \"" + categoria.getNome() + "\" não está mais disponível.");
		}
		return categoria;
	}

	private Set<CaracteristicaAlimentar> caracteristicasEscolhidas(Receita receita, List<Long> ids) {
		Set<Long> escolhidos = semRepeticao(ids);
		Set<Long> jaUsados = new HashSet<>();
		receita.getCaracteristicas().forEach(c -> jaUsados.add(c.getId()));

		List<CaracteristicaAlimentar> encontradas = caracteristicaRepository.findAllById(escolhidos);
		if (encontradas.size() != escolhidos.size()) {
			throw new RegraDeNegocioException("Uma das características alimentares escolhidas não existe.");
		}
		for (CaracteristicaAlimentar caracteristica : encontradas) {
			if (!caracteristica.isAtivo() && !jaUsados.contains(caracteristica.getId())) {
				throw new RegraDeNegocioException(
						"A característica \"" + caracteristica.getNome() + "\" não está mais disponível.");
			}
		}
		return new LinkedHashSet<>(encontradas);
	}

	private Set<Ocasiao> ocasioesEscolhidas(Receita receita, List<Long> ids) {
		Set<Long> escolhidos = semRepeticao(ids);
		if (escolhidos.isEmpty()) {
			throw new RegraDeNegocioException("Escolha pelo menos uma ocasião.");
		}
		Set<Long> jaUsados = new HashSet<>();
		receita.getOcasioes().forEach(o -> jaUsados.add(o.getId()));

		List<Ocasiao> encontradas = ocasiaoRepository.findAllById(escolhidos);
		if (encontradas.size() != escolhidos.size()) {
			throw new RegraDeNegocioException("Uma das ocasiões escolhidas não existe.");
		}
		for (Ocasiao ocasiao : encontradas) {
			if (!ocasiao.isAtivo() && !jaUsados.contains(ocasiao.getId())) {
				throw new RegraDeNegocioException("A ocasião \"" + ocasiao.getNome() + "\" não está mais disponível.");
			}
		}
		return new LinkedHashSet<>(encontradas);
	}

	private List<ReceitaIngrediente> itensEscolhidos(Receita receita, List<ItemReceitaFormulario> linhas) {
		Set<Long> ingredientesJaUsados = new HashSet<>();
		Set<Long> unidadesJaUsadas = new HashSet<>();
		for (ReceitaIngrediente antigo : receita.getIngredientes()) {
			ingredientesJaUsados.add(antigo.getIngrediente().getId());
			if (antigo.getUnidadeMedida() != null) {
				unidadesJaUsadas.add(antigo.getUnidadeMedida().getId());
			}
		}

		List<ReceitaIngrediente> itens = new ArrayList<>();
		Set<Long> ingredientesDestaLista = new HashSet<>();
		for (ItemReceitaFormulario linha : linhas == null ? List.<ItemReceitaFormulario>of() : linhas) {
			// Linha nula: sobra de índice pulado no formulário. Linha vazia: não preenchida.
			if (linha == null || linha.estaVazio()) {
				continue;
			}
			if (linha.getIngredienteId() == null) {
				throw new RegraDeNegocioException("Escolha o ingrediente em todas as linhas preenchidas.");
			}
			if ((linha.getQuantidade() == null) != (linha.getUnidadeMedidaId() == null)) {
				throw new RegraDeNegocioException("Informe a quantidade e a unidade juntas, "
						+ "ou deixe as duas em branco para um ingrediente a gosto.");
			}

			Ingrediente ingrediente = ingredienteRepository.findById(linha.getIngredienteId())
					.orElseThrow(() -> new RegraDeNegocioException("Um dos ingredientes escolhidos não existe."));
			if (!ingredientesDestaLista.add(ingrediente.getId())) {
				throw new RegraDeNegocioException(
						"O ingrediente \"" + ingrediente.getNome() + "\" aparece mais de uma vez.");
			}
			if (!ingrediente.isAtivo() && !ingredientesJaUsados.contains(ingrediente.getId())) {
				throw new RegraDeNegocioException(
						"O ingrediente \"" + ingrediente.getNome() + "\" não está mais disponível.");
			}

			ReceitaIngrediente item = new ReceitaIngrediente();
			item.setReceita(receita);
			item.setIngrediente(ingrediente);
			item.setQuantidade(linha.getQuantidade());
			item.setUnidadeMedida(unidadeEscolhida(linha.getUnidadeMedidaId(), unidadesJaUsadas));
			item.setObservacao(TextoNormalizado.opcional(linha.getObservacao()));
			item.setOrdem(itens.size());
			itens.add(item);
		}

		if (itens.isEmpty()) {
			throw new RegraDeNegocioException("Inclua pelo menos um ingrediente.");
		}
		if (itens.size() > ReceitaFormulario.MAXIMO_DE_INGREDIENTES) {
			throw new RegraDeNegocioException(
					"A receita pode ter no máximo " + ReceitaFormulario.MAXIMO_DE_INGREDIENTES + " ingredientes.");
		}
		return itens;
	}

	private UnidadeMedida unidadeEscolhida(Long unidadeId, Set<Long> unidadesJaUsadas) {
		if (unidadeId == null) {
			return null;
		}
		UnidadeMedida unidade = unidadeRepository.findById(unidadeId)
				.orElseThrow(() -> new RegraDeNegocioException("Uma das unidades de medida escolhidas não existe."));
		if (!unidade.isAtivo() && !unidadesJaUsadas.contains(unidadeId)) {
			throw new RegraDeNegocioException(
					"A unidade de medida \"" + unidade.getNome() + "\" não está mais disponível.");
		}
		return unidade;
	}

	// ------------------------------------------------------------------ apoio

	private Receita buscar(Long id) {
		return receitaRepository.buscarCompleta(id).orElseThrow(ReceitaService::naoEncontrada);
	}

	private Receita buscarDoAutor(Long id, Long usuarioId) {
		Receita receita = buscar(id);
		if (!receita.getAutor().getId().equals(usuarioId)) {
			throw new AccessDeniedException("Só o autor pode alterar ou excluir a receita.");
		}
		return receita;
	}

	private Page<Receita> buscarDoAutorPaginado(Long autorId, int pagina) {
		return receitaRepository.findByAutorIdOrderByPublicadaEmDesc(autorId,
				PageRequest.of(Math.max(pagina, 0), Paginacao.TAMANHO_PAGINA));
	}

	private Page<Receita> buscarTodasPaginado(int pagina) {
		return receitaRepository
				.findAllByOrderByPublicadaEmDesc(PageRequest.of(Math.max(pagina, 0), Paginacao.TAMANHO_PAGINA));
	}

	private static Set<Long> semRepeticao(List<Long> ids) {
		Set<Long> unicos = new LinkedHashSet<>();
		if (ids != null) {
			for (Long id : ids) {
				if (id != null) {
					unicos.add(id);
				}
			}
		}
		return unicos;
	}

	private static String nomeComIcone(Categoria categoria) {
		return categoria.getIcone() == null ? categoria.getNome() : categoria.getIcone() + " " + categoria.getNome();
	}

	private static RegistroNaoEncontradoException naoEncontrada() {
		return new RegistroNaoEncontradoException("Receita não encontrada.");
	}
}
