package volvet.meu_cardapio.receita;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentarRepository;
import volvet.meu_cardapio.categoria.Categoria;
import volvet.meu_cardapio.categoria.CategoriaRepository;
import volvet.meu_cardapio.compartilhado.Iniciais;
import volvet.meu_cardapio.compartilhado.TempoRelativo;
import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;
import volvet.meu_cardapio.compartilhado.web.Paginacao;
import volvet.meu_cardapio.ocasiao.OcasiaoRepository;
import volvet.meu_cardapio.usuario.Usuario;
import volvet.meu_cardapio.usuario.UsuarioRepository;

/**
 * Consultas da comunidade: o feed, o Explorar e as receitas de um autor. As
 * três telas mostram a mesma coisa (uma página de cartões de receita); o que
 * muda são os filtros.
 *
 * Só aparecem receitas publicadas, de autores com a conta ativa, sempre da
 * mais recente para a mais antiga.
 *
 * Cuidado com o desempenho: para montar uma página de cartões, este serviço
 * faz um número FIXO de consultas, não importa quantas receitas a página
 * tenha (a página, a contagem, as ocasiões, as características e as fotos).
 */
@Service
public class ReceitaConsultaService {

	private final ReceitaRepository receitaRepository;
	private final ImagemReceitaRepository imagemRepository;
	private final UsuarioRepository usuarioRepository;
	private final CategoriaRepository categoriaRepository;
	private final OcasiaoRepository ocasiaoRepository;
	private final CaracteristicaAlimentarRepository caracteristicaRepository;
	private final Clock clock;

	public ReceitaConsultaService(ReceitaRepository receitaRepository, ImagemReceitaRepository imagemRepository,
			UsuarioRepository usuarioRepository, CategoriaRepository categoriaRepository,
			OcasiaoRepository ocasiaoRepository, CaracteristicaAlimentarRepository caracteristicaRepository,
			Clock clock) {
		this.receitaRepository = receitaRepository;
		this.imagemRepository = imagemRepository;
		this.usuarioRepository = usuarioRepository;
		this.categoriaRepository = categoriaRepository;
		this.ocasiaoRepository = ocasiaoRepository;
		this.caracteristicaRepository = caracteristicaRepository;
		this.clock = clock;
	}

	/**
	 * Uma página de cartões de receita que atendem aos filtros. Com o filtro
	 * vazio, é o feed.
	 *
	 * @param usuarioId quem está vendo (para marcar os cartões das receitas dele)
	 */
	@Transactional(readOnly = true)
	public Page<CartaoReceita> buscar(FiltroReceitas filtro, int pagina, Long usuarioId) {
		Specification<Receita> consulta = ReceitaEspecificacao.visiveisCom(filtro);
		Page<Receita> receitas = Paginacao.dentroDoLimite(buscarPagina(consulta, pagina),
				numero -> buscarPagina(consulta, numero));

		List<Long> ids = receitas.getContent().stream().map(Receita::getId).toList();
		Map<Long, List<String>> etiquetas = etiquetasDas(ids);
		Map<Long, Long> fotos = versoesDasFotosDas(ids);
		LocalDateTime agora = LocalDateTime.now(clock);

		return receitas.map(receita -> CartaoReceita.builder()
				.id(receita.getId())
				.titulo(receita.getTitulo())
				.descricao(receita.getDescricao())
				.categoria(nomeComIcone(receita.getCategoria()))
				.autorId(receita.getAutor().getId())
				.autorNome(receita.getAutor().getNome())
				.autorIniciais(Iniciais.de(receita.getAutor().getNome()))
				.publicadaHa(TempoRelativo.desde(receita.getPublicadaEm(), agora))
				.tempoPreparoMinutos(receita.getTempoPreparoMinutos())
				.dificuldade(receita.getDificuldade().getRotulo())
				.rendimentoPorcoes(receita.getRendimentoPorcoes())
				.etiquetas(etiquetas.getOrDefault(receita.getId(), List.of()))
				.fotoVersao(fotos.get(receita.getId()))
				.doAutor(receita.getAutor().getId().equals(usuarioId))
				.build());
	}

	/**
	 * O autor, para o cabeçalho da página dele.
	 *
	 * @throws RegistroNaoEncontradoException se não existir ou se a conta estiver
	 *                                        desativada
	 */
	@Transactional(readOnly = true)
	public PerfilAutor perfilDoAutor(Long autorId) {
		Usuario autor = usuarioRepository.findById(autorId).filter(Usuario::isAtivo)
				.orElseThrow(() -> new RegistroNaoEncontradoException("Autor não encontrado."));
		return new PerfilAutor(autor.getId(), autor.getNome(), Iniciais.de(autor.getNome()), autor.getCriadoEm());
	}

	/** As opções das listas de filtro (só registros ativos). */
	@Transactional(readOnly = true)
	public OpcoesFiltro opcoesDeFiltro() {
		return new OpcoesFiltro(categoriaRepository.findByAtivoTrueOrderByNomeAsc(),
				ocasiaoRepository.findByAtivoTrueOrderByOrdemAscNomeAsc(),
				caracteristicaRepository.findByAtivoTrueOrderByNomeAsc());
	}

	// ------------------------------------------------------------------ apoio

	/** Mais recentes primeiro; o id desempata receitas publicadas no mesmo instante. */
	private Page<Receita> buscarPagina(Specification<Receita> consulta, int pagina) {
		Sort ordem = Sort.by(Sort.Direction.DESC, "publicadaEm").and(Sort.by(Sort.Direction.DESC, "id"));
		return receitaRepository.findAll(consulta, PageRequest.of(Math.max(pagina, 0), Paginacao.TAMANHO_PAGINA, ordem));
	}

	/** Para cada receita: as características (em ordem alfabética) e depois as ocasiões (na ordem do dia). */
	private Map<Long, List<String>> etiquetasDas(List<Long> ids) {
		Map<Long, List<String>> etiquetas = new HashMap<>();
		if (ids.isEmpty()) {
			return etiquetas;
		}
		List<Object[]> caracteristicas = new ArrayList<>(receitaRepository.buscarCaracteristicasDas(ids));
		caracteristicas.sort(Comparator.comparing(linha -> (String) linha[1]));
		for (Object[] linha : caracteristicas) {
			etiquetas.computeIfAbsent((Long) linha[0], id -> new ArrayList<>()).add((String) linha[1]);
		}

		List<Object[]> ocasioes = new ArrayList<>(receitaRepository.buscarOcasioesDas(ids));
		ocasioes.sort(Comparator.comparing(linha -> (Integer) linha[2]));
		for (Object[] linha : ocasioes) {
			etiquetas.computeIfAbsent((Long) linha[0], id -> new ArrayList<>()).add((String) linha[1]);
		}
		return etiquetas;
	}

	private Map<Long, Long> versoesDasFotosDas(List<Long> ids) {
		Map<Long, Long> versoes = new HashMap<>();
		if (!ids.isEmpty()) {
			for (Object[] linha : imagemRepository.buscarVersoesDas(ids)) {
				versoes.put((Long) linha[0], (Long) linha[1]);
			}
		}
		return versoes;
	}

	private static String nomeComIcone(Categoria categoria) {
		return categoria.getIcone() == null ? categoria.getNome() : categoria.getIcone() + " " + categoria.getNome();
	}
}
