package volvet.meu_cardapio.receita;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import volvet.meu_cardapio.apoio.DadosTeste;
import volvet.meu_cardapio.apoio.ImagensTeste;
import volvet.meu_cardapio.categoria.CategoriaRepository;
import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;
import volvet.meu_cardapio.ingrediente.Ingrediente;
import volvet.meu_cardapio.ingrediente.IngredienteRepository;
import volvet.meu_cardapio.ocasiao.OcasiaoRepository;
import volvet.meu_cardapio.unidade.UnidadeMedida;
import volvet.meu_cardapio.unidade.UnidadeMedidaRepository;
import volvet.meu_cardapio.usuario.Perfil;
import volvet.meu_cardapio.usuario.Usuario;
import volvet.meu_cardapio.usuario.UsuarioRepository;

/**
 * Teste de integração das receitas, com o PostgreSQL de verdade (banco
 * meu_cardapio_teste) e os dados iniciais dos cadastros (migração V3).
 *
 * Confere o que os simulados não confirmam: as migrações V4 e V5, o mapeamento dos
 * relacionamentos, a consulta que traz a receita inteira, a troca da lista de
 * ingredientes na edição e as restrições do banco.
 *
 * entityManager.flush() manda as alterações pendentes para o banco, e clear()
 * faz o Hibernate esquecer o que tem em memória. Usar os dois antes de ler
 * garante que o teste confere o que foi realmente gravado.
 */
@SpringBootTest
@ActiveProfiles("teste")
@Transactional
class ReceitaIntegracaoTest {

	@Autowired
	private ReceitaService receitaService;

	@Autowired
	private ReceitaRepository receitaRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private OcasiaoRepository ocasiaoRepository;

	@Autowired
	private IngredienteRepository ingredienteRepository;

	@Autowired
	private UnidadeMedidaRepository unidadeRepository;

	@Autowired
	private FotoReceitaService fotoService;

	@Autowired
	private ImagemReceitaRepository imagemRepository;

	@Autowired
	private EntityManager entityManager;

	private Usuario autora;
	private Usuario outraPessoa;

	@BeforeEach
	void criarUsuarios() {
		autora = usuarioRepository.save(DadosTeste.usuarioNovo("autora@exemplo.com", Perfil.USUARIO));
		outraPessoa = usuarioRepository.save(DadosTeste.usuarioNovo("outra@exemplo.com", Perfil.USUARIO));
	}

	// ------------------------------------------------------------------ apoio

	private Long categoria(String nome) {
		return categoriaRepository.findAll().stream().filter(c -> c.getNome().equals(nome)).findFirst().orElseThrow()
				.getId();
	}

	private Long ocasiao(String nome) {
		return ocasiaoRepository.findAll().stream().filter(o -> o.getNome().equals(nome)).findFirst().orElseThrow()
				.getId();
	}

	private Ingrediente ingrediente(String nome) {
		return ingredienteRepository.findAll().stream().filter(i -> i.getNome().equals(nome)).findFirst()
				.orElseThrow();
	}

	private UnidadeMedida unidade(String nome) {
		return unidadeRepository.findAll().stream().filter(u -> u.getNome().equals(nome)).findFirst().orElseThrow();
	}

	private static ItemReceitaFormulario linha(Long ingredienteId, String quantidade, Long unidadeId) {
		ItemReceitaFormulario linha = new ItemReceitaFormulario();
		linha.setIngredienteId(ingredienteId);
		linha.setQuantidade(quantidade == null ? null : new BigDecimal(quantidade));
		linha.setUnidadeMedidaId(unidadeId);
		return linha;
	}

	/** Bolo simples: Bolos e tortas, Lanche, 2 xícaras de farinha e sal a gosto. */
	private ReceitaFormulario bolo(String titulo) {
		ReceitaFormulario formulario = new ReceitaFormulario();
		formulario.setTitulo(titulo);
		formulario.setModoPreparo("Misture tudo.\nAsse por 40 minutos.");
		formulario.setTempoPreparoMinutos(50);
		formulario.setDificuldade(Dificuldade.FACIL);
		formulario.setRendimentoPorcoes(8);
		formulario.setCategoriaId(categoria("Bolos e tortas"));
		formulario.getOcasiaoIds().add(ocasiao("Lanche"));
		formulario.getOcasiaoIds().add(ocasiao("Café da manhã"));
		formulario.getItens().add(linha(ingrediente("Farinha de trigo").getId(), "2", unidade("Xícara").getId()));
		formulario.getItens().add(linha(ingrediente("Sal").getId(), null, null));
		return formulario;
	}

	private void gravarEEsquecer() {
		entityManager.flush();
		entityManager.clear();
	}

	// ------------------------------------------------------------------ testes

	@Test
	void publicaERecarregaAReceitaInteiraDoBanco() {
		Long id = receitaService.publicar(bolo("Bolo simples"), autora.getId()).getId();
		gravarEEsquecer();

		ReceitaDetalhe detalhe = receitaService.detalhar(id, outraPessoa.getId(), false);

		assertThat(detalhe.getTitulo()).isEqualTo("Bolo simples");
		assertThat(detalhe.getCategoria()).endsWith("Bolos e tortas");
		assertThat(detalhe.getAutor()).isEqualTo(autora.getNome());
		assertThat(detalhe.getOcasioes()).containsExactly("Café da manhã", "Lanche");
		assertThat(detalhe.getIngredientes()).containsExactly("2 xíc. de Farinha de trigo", "Sal a gosto");
		assertThat(detalhe.getModoPreparo()).isEqualTo("Misture tudo.\nAsse por 40 minutos.");
	}

	/**
	 * A farinha continua na receita, com outra quantidade. Se os itens antigos
	 * não fossem apagados antes de os novos entrarem, o banco recusaria a edição
	 * pela restrição "um ingrediente por receita".
	 */
	@Test
	void edicaoTrocaAListaMantendoUmIngredienteQueJaEstavaNela() {
		Long id = receitaService.publicar(bolo("Bolo simples"), autora.getId()).getId();
		gravarEEsquecer();

		ReceitaFormulario edicao = bolo("Bolo de ovos");
		edicao.getItens().clear();
		edicao.getItens().add(linha(ingrediente("Ovo").getId(), "3", unidade("Unidade").getId()));
		edicao.getItens().add(linha(ingrediente("Farinha de trigo").getId(), "2.5", unidade("Xícara").getId()));
		receitaService.editar(id, edicao, autora.getId());
		gravarEEsquecer();

		ReceitaDetalhe detalhe = receitaService.detalhar(id, autora.getId(), false);
		assertThat(detalhe.getTitulo()).isEqualTo("Bolo de ovos");
		assertThat(detalhe.getIngredientes()).containsExactly("3 un de Ovo", "2,5 xíc. de Farinha de trigo");
	}

	@Test
	void formularioDeEdicaoVoltaComOQueFoiGravado() {
		Long id = receitaService.publicar(bolo("Bolo simples"), autora.getId()).getId();
		gravarEEsquecer();

		ReceitaFormulario formulario = receitaService.formularioDe(id, autora.getId());

		assertThat(formulario.getCategoriaId()).isEqualTo(categoria("Bolos e tortas"));
		assertThat(formulario.getOcasiaoIds()).containsExactlyInAnyOrder(ocasiao("Lanche"), ocasiao("Café da manhã"));
		assertThat(formulario.getItens()).hasSize(2);
		assertThat(formulario.getItens().get(0).getQuantidade()).isEqualByComparingTo("2");
		assertThat(formulario.getItens().get(1).getQuantidade()).isNull();
	}

	@Test
	void excluirApagaAReceitaComItensELigacoes() {
		Long id = receitaService.publicar(bolo("Bolo simples"), autora.getId()).getId();
		gravarEEsquecer();

		receitaService.excluir(id, autora.getId());
		gravarEEsquecer();

		assertThat(receitaRepository.findById(id)).isEmpty();
		assertThat(linhasDe("receita_ingrediente", id)).isZero();
		assertThat(linhasDe("receita_ocasiao", id)).isZero();
		// O ingrediente do catálogo continua existindo.
		assertThat(ingrediente("Farinha de trigo")).isNotNull();
	}

	private long linhasDe(String tabela, Long receitaId) {
		Number total = (Number) entityManager
				.createNativeQuery("select count(*) from " + tabela + " where receita_id = :id")
				.setParameter("id", receitaId).getSingleResult();
		return total.longValue();
	}

	@Test
	void minhasReceitasTrazSoAsDoAutorDaMaisRecenteParaAMaisAntiga() {
		receitaService.publicar(bolo("Bolo da autora"), autora.getId());
		receitaService.publicar(bolo("Bolo de outra pessoa"), outraPessoa.getId());
		gravarEEsquecer();

		Page<ReceitaResumo> pagina = receitaService.minhas(autora.getId(), 0);

		assertThat(pagina.getContent()).extracting(ReceitaResumo::getTitulo).containsExactly("Bolo da autora");
		assertThat(pagina.getContent().get(0).getCategoria()).isEqualTo("Bolos e tortas");
	}

	@Test
	void receitaOcultaSomeParaOsOutrosMasNaoParaAAutoraNemParaAModeracao() {
		Long id = receitaService.publicar(bolo("Bolo simples"), autora.getId()).getId();
		receitaService.alterarSituacao(id, SituacaoReceita.OCULTA);
		gravarEEsquecer();

		assertThatThrownBy(() -> receitaService.detalhar(id, outraPessoa.getId(), false))
				.isInstanceOf(RegistroNaoEncontradoException.class);
		assertThat(receitaService.detalhar(id, autora.getId(), false).isOculta()).isTrue();
		assertThat(receitaService.todas(0).getContent()).extracting(ReceitaResumo::getTitulo).contains("Bolo simples");
	}

	// ------------------------------------------------------------------ foto

	@Test
	void fotoEGravadaNoBancoERecuperadaInteira() {
		Long id = receitaService.publicar(bolo("Bolo simples"), autora.getId()).getId();

		fotoService.salvar(id, autora.getId(), ImagensTeste.png(2000, 1500));
		gravarEEsquecer();

		byte[] foto = fotoService.foto(id, outraPessoa.getId(), false).orElseThrow();
		byte[] miniatura = fotoService.miniatura(id, outraPessoa.getId(), false).orElseThrow();
		ImagemReceita gravada = imagemRepository.findByReceitaId(id).orElseThrow();
		assertThat(foto).isEqualTo(gravada.getConteudo()).hasSize(gravada.getTamanhoBytes());
		assertThat(miniatura).isEqualTo(gravada.getMiniatura());
		assertThat(miniatura.length).isLessThan(foto.length);
		assertThat(gravada.getLargura()).isEqualTo(1600);
		assertThat(gravada.getAltura()).isEqualTo(1200);
		assertThat(fotoService.versao(id)).hasValue(gravada.getId());
	}

	/** A restrição UNIQUE permite só uma foto por receita; a troca apaga a antiga antes. */
	@Test
	void trocarAFotoDeixaSoUmaEMudaAVersao() {
		Long id = receitaService.publicar(bolo("Bolo simples"), autora.getId()).getId();
		fotoService.salvar(id, autora.getId(), ImagensTeste.png(800, 600));
		gravarEEsquecer();
		Long versaoAntiga = fotoService.versao(id).orElseThrow();

		fotoService.salvar(id, autora.getId(), ImagensTeste.jpeg(600, 800));
		gravarEEsquecer();

		assertThat(linhasDe("imagem_receita", id)).isEqualTo(1);
		assertThat(fotoService.versao(id).orElseThrow()).isNotEqualTo(versaoAntiga);
		assertThat(imagemRepository.findByReceitaId(id).orElseThrow().getAltura()).isEqualTo(800);
	}

	@Test
	void removerAFotoMantemAReceita() {
		Long id = receitaService.publicar(bolo("Bolo simples"), autora.getId()).getId();
		fotoService.salvar(id, autora.getId(), ImagensTeste.png(800, 600));
		gravarEEsquecer();

		fotoService.remover(id, autora.getId());
		gravarEEsquecer();

		assertThat(fotoService.versao(id)).isEmpty();
		assertThat(fotoService.foto(id, autora.getId(), false)).isEmpty();
		assertThat(receitaRepository.findById(id)).isPresent();
	}

	/** O ON DELETE CASCADE do banco apaga a foto junto com a receita. */
	@Test
	void excluirAReceitaApagaAFoto() {
		Long id = receitaService.publicar(bolo("Bolo simples"), autora.getId()).getId();
		fotoService.salvar(id, autora.getId(), ImagensTeste.png(800, 600));
		gravarEEsquecer();

		receitaService.excluir(id, autora.getId());
		gravarEEsquecer();

		assertThat(linhasDe("imagem_receita", id)).isZero();
	}

	@Test
	void fotoDeReceitaOcultaNaoEEntregueAOutrosUsuarios() {
		Long id = receitaService.publicar(bolo("Bolo simples"), autora.getId()).getId();
		fotoService.salvar(id, autora.getId(), ImagensTeste.png(800, 600));
		receitaService.alterarSituacao(id, SituacaoReceita.OCULTA);
		gravarEEsquecer();

		assertThat(fotoService.foto(id, outraPessoa.getId(), false)).isEmpty();
		assertThat(fotoService.foto(id, autora.getId(), false)).isPresent();
		assertThat(fotoService.miniatura(id, outraPessoa.getId(), true)).isPresent();
	}

	/** A restrição CHECK protege a regra mesmo se alguém pular o ReceitaService. */
	@Test
	void bancoRecusaQuantidadeSemUnidade() {
		Receita receita = receitaService.publicar(bolo("Bolo simples"), autora.getId());
		entityManager.flush();

		ReceitaIngrediente semUnidade = new ReceitaIngrediente();
		semUnidade.setReceita(receita);
		semUnidade.setIngrediente(ingrediente("Ovo"));
		semUnidade.setQuantidade(new BigDecimal("3"));
		semUnidade.setOrdem(9);
		receita.getIngredientes().add(semUnidade);

		assertThatThrownBy(() -> receitaRepository.saveAndFlush(receita))
				.isInstanceOf(DataIntegrityViolationException.class);
	}
}
