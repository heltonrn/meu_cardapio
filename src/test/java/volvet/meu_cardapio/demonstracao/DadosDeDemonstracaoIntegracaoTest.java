package volvet.meu_cardapio.demonstracao;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import volvet.meu_cardapio.ingrediente.IngredienteRepository;
import volvet.meu_cardapio.receita.ReceitaRepository;
import volvet.meu_cardapio.receita.ReceitaService;
import volvet.meu_cardapio.usuario.Perfil;
import volvet.meu_cardapio.usuario.Usuario;
import volvet.meu_cardapio.usuario.UsuarioRepository;

/**
 * Os dados de demonstração precisam passar pelas mesmas regras de uma receita
 * digitada na tela. Este teste carrega tudo no banco de teste e confere que
 * nenhuma receita foi recusada.
 *
 * No perfil "teste" a carga automática fica desligada; aqui ela é chamada à
 * mão. Como o teste é @Transactional, tudo é desfeito no final.
 */
@SpringBootTest
@ActiveProfiles("teste")
@Transactional
class DadosDeDemonstracaoIntegracaoTest {

	private static final int TOTAL_DE_RECEITAS = 19;

	@Autowired
	private DadosDeDemonstracao dadosDeDemonstracao;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private ReceitaRepository receitaRepository;

	@Autowired
	private ReceitaService receitaService;

	@Autowired
	private IngredienteRepository ingredienteRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void carregaQuatroUsuariosETodasAsReceitas() {
		long receitasAntes = receitaRepository.count();

		int publicadas = dadosDeDemonstracao.carregar("senha-de-teste");

		assertThat(publicadas).isEqualTo(TOTAL_DE_RECEITAS);
		assertThat(receitaRepository.count()).isEqualTo(receitasAntes + TOTAL_DE_RECEITAS);
		assertThat(usuarioRepository.existsByEmail(DadosDeDemonstracao.EMAIL_MARIANA)).isTrue();
		assertThat(usuarioRepository.existsByEmail(DadosDeDemonstracao.EMAIL_RAFAEL)).isTrue();
		assertThat(usuarioRepository.existsByEmail(DadosDeDemonstracao.EMAIL_JOANA)).isTrue();
		assertThat(usuarioRepository.existsByEmail(DadosDeDemonstracao.EMAIL_LUCAS)).isTrue();
	}

	@Test
	void usuariosSaoComunsEASenhaFicaGravadaComoHash() {
		dadosDeDemonstracao.carregar("senha-de-teste");

		Usuario mariana = usuarioRepository.findByEmail(DadosDeDemonstracao.EMAIL_MARIANA).orElseThrow();

		assertThat(mariana.getPerfil()).isEqualTo(Perfil.USUARIO);
		assertThat(mariana.getSenhaHash()).isNotEqualTo("senha-de-teste");
		assertThat(passwordEncoder.matches("senha-de-teste", mariana.getSenhaHash())).isTrue();
		assertThat(receitaService.minhas(mariana.getId(), 0).getTotalElements()).isEqualTo(5);
	}

	@Test
	void ingredientesQueFaltavamNoCatalogoSaoCadastrados() {
		assertThat(ingredienteRepository.existsByNomeIgnoreCase("Macarrão")).isFalse();

		dadosDeDemonstracao.carregar("senha-de-teste");

		assertThat(ingredienteRepository.existsByNomeIgnoreCase("Macarrão")).isTrue();
	}

	@Test
	void segundaCargaNaoFazNadaENaoDuplica() {
		dadosDeDemonstracao.carregar("senha-de-teste");
		long receitasDepoisDaPrimeira = receitaRepository.count();

		int publicadas = dadosDeDemonstracao.carregar("senha-de-teste");

		assertThat(publicadas).isZero();
		assertThat(receitaRepository.count()).isEqualTo(receitasDepoisDaPrimeira);
	}

	@Test
	void senhaCurtaNaoCarregaNada() {
		assertThat(dadosDeDemonstracao.carregar("curta")).isZero();
		assertThat(usuarioRepository.existsByEmail(DadosDeDemonstracao.EMAIL_MARIANA)).isFalse();
	}
}
