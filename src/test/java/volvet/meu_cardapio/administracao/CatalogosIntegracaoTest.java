package volvet.meu_cardapio.administracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import volvet.meu_cardapio.apoio.DadosTeste;
import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentarService;
import volvet.meu_cardapio.categoria.Categoria;
import volvet.meu_cardapio.categoria.CategoriaFormulario;
import volvet.meu_cardapio.categoria.CategoriaService;
import volvet.meu_cardapio.compartilhado.excecao.NomeEmUsoException;
import volvet.meu_cardapio.compartilhado.web.Paginacao;
import volvet.meu_cardapio.ingrediente.Ingrediente;
import volvet.meu_cardapio.ingrediente.IngredienteFormulario;
import volvet.meu_cardapio.ingrediente.IngredienteRepository;
import volvet.meu_cardapio.ingrediente.IngredienteService;
import volvet.meu_cardapio.ocasiao.OcasiaoService;
import volvet.meu_cardapio.unidade.UnidadeMedidaService;

/**
 * Teste de integração dos cadastros de referência, com o PostgreSQL de verdade
 * (banco meu_cardapio_teste).
 *
 * Confere o que só o banco pode confirmar: as migrações V2 e V3 rodam, as
 * cinco entidades batem com as tabelas, as consultas geradas pelo Spring Data
 * funcionam e os índices únicos barram nomes repetidos.
 *
 * Os dados iniciais da migração V3 existem neste banco; os testes contam com
 * eles. Tudo o que o teste grava é desfeito no final (@Transactional).
 */
@SpringBootTest
@ActiveProfiles("teste")
@Transactional
class CatalogosIntegracaoTest {

	@Autowired
	private CategoriaService categoriaService;

	@Autowired
	private CaracteristicaAlimentarService caracteristicaAlimentarService;

	@Autowired
	private OcasiaoService ocasiaoService;

	@Autowired
	private IngredienteService ingredienteService;

	@Autowired
	private UnidadeMedidaService unidadeMedidaService;

	@Autowired
	private IngredienteRepository ingredienteRepository;

	@Test
	void dadosIniciaisForamCarregadosNosCincoCadastros() {
		assertThat(categoriaService.listar("", 0).getTotalElements()).isGreaterThanOrEqualTo(17);
		assertThat(caracteristicaAlimentarService.listar("", 0).getTotalElements()).isGreaterThanOrEqualTo(8);
		assertThat(ocasiaoService.listar("", 0).getTotalElements()).isGreaterThanOrEqualTo(7);
		assertThat(ingredienteService.listar("", 0).getTotalElements()).isGreaterThanOrEqualTo(10);
		assertThat(unidadeMedidaService.listar("", 0).getTotalElements()).isGreaterThanOrEqualTo(9);
	}

	@Test
	void categoriasVemEmOrdemAlfabetica() {
		Page<Categoria> pagina = categoriaService.listar("", 0);

		assertThat(pagina.getContent()).extracting(Categoria::getNome).startsWith("Acompanhamentos", "Aves",
				"Bebidas");
	}

	/** São 17 categorias nos dados iniciais: 10 na primeira página, o resto na segunda. */
	@Test
	void listaVemComNoMaximoDezRegistrosPorPagina() {
		Page<Categoria> primeira = categoriaService.listar("", 0);
		Page<Categoria> segunda = categoriaService.listar("", 1);

		assertThat(primeira.getContent()).hasSize(Paginacao.TAMANHO_PAGINA);
		assertThat(primeira.getTotalPages()).isGreaterThanOrEqualTo(2);
		assertThat(segunda.getContent()).isNotEmpty().doesNotContainAnyElementsOf(primeira.getContent());
	}

	@Test
	void paginaAlemDoFimMostraAUltimaQueExiste() {
		Page<Categoria> pagina = categoriaService.listar("", 99);

		assertThat(pagina.getContent()).isNotEmpty();
		assertThat(pagina.getNumber()).isEqualTo(pagina.getTotalPages() - 1);
	}

	@Test
	void buscaEncontraPorTrechoDoNomeSemDiferenciarMaiusculas() {
		Page<Ingrediente> pagina = ingredienteService.listar("LEITE", 0);

		assertThat(pagina.getContent()).extracting(Ingrediente::getNome).containsExactly("Leite desnatado",
				"Leite integral");
	}

	@Test
	void servicoRecusaNomeRepetidoComOutraGrafia() {
		IngredienteFormulario formulario = new IngredienteFormulario();
		formulario.setNome("  farinha   DE trigo ");

		assertThatThrownBy(() -> ingredienteService.cadastrar(formulario)).isInstanceOf(NomeEmUsoException.class);
	}

	/** Mesmo sem passar pelo serviço, o índice único do banco barra a repetição. */
	@Test
	void bancoRecusaNomeRepetidoComOutraGrafia() {
		Ingrediente repetido = new Ingrediente();
		repetido.setNome("FARINHA DE TRIGO");
		repetido.setAtivo(true);
		repetido.setCriadoEm(DadosTeste.AGORA);
		repetido.setAtualizadoEm(DadosTeste.AGORA);

		assertThatThrownBy(() -> ingredienteRepository.saveAndFlush(repetido))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void cadastraEditaEInativaUmaCategoriaDeVerdade() {
		CategoriaFormulario formulario = new CategoriaFormulario();
		formulario.setNome("Petiscos");
		formulario.setIcone("🍢");
		Categoria categoria = categoriaService.cadastrar(formulario);

		formulario.setNome("Petiscos e entradas");
		categoriaService.editar(categoria.getId(), formulario);
		categoriaService.alterarSituacao(categoria.getId(), false);

		Categoria gravada = categoriaService.buscar(categoria.getId());
		assertThat(gravada.getNome()).isEqualTo("Petiscos e entradas");
		assertThat(gravada.getIcone()).isEqualTo("🍢");
		assertThat(gravada.isAtivo()).isFalse();
	}
}
