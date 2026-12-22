package volvet.meu_cardapio.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Regras de negócio do cadastro de usuários.
 *
 * Teste de unidade: não sobe o Spring nem usa banco. O repositório é simulado
 * com o Mockito; o mapeador (MapStruct) e o codificador de senha (BCrypt) são
 * os de verdade; o relógio é parado, para a data esperada ser sempre a mesma.
 */
class UsuarioServiceTest {

	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
	private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"), FUSO);

	private UsuarioRepository usuarioRepository;
	private PasswordEncoder passwordEncoder;
	private UsuarioService usuarioService;

	@BeforeEach
	void preparar() {
		usuarioRepository = mock(UsuarioRepository.class);
		// Força 4: a menor do BCrypt, para o teste rodar rápido.
		passwordEncoder = new BCryptPasswordEncoder(4);
		usuarioService = new UsuarioService(usuarioRepository, Mappers.getMapper(UsuarioMapper.class),
				passwordEncoder, RELOGIO);

		// save devolve o próprio objeto recebido, como o repositório de verdade.
		when(usuarioRepository.save(any(Usuario.class))).then(returnsFirstArg());
	}

	private static CadastroFormulario formulario(String nome, String email, String senha) {
		CadastroFormulario formulario = new CadastroFormulario();
		formulario.setNome(nome);
		formulario.setEmail(email);
		formulario.setSenha(senha);
		formulario.setConfirmacaoSenha(senha);
		return formulario;
	}

	@Test
	void cadastroPublicoCriaUsuarioComumAtivo() {
		Usuario usuario = usuarioService.cadastrar(formulario("Maria Alves", "maria@exemplo.com", "senha-segura"));

		assertThat(usuario.getNome()).isEqualTo("Maria Alves");
		assertThat(usuario.getPerfil()).isEqualTo(Perfil.USUARIO);
		assertThat(usuario.isAtivo()).isTrue();
		verify(usuarioRepository).save(usuario);
	}

	@Test
	void emailEGravadoEmMinusculasESemEspacos() {
		Usuario usuario = usuarioService.cadastrar(formulario("Maria Alves", "  Maria@Exemplo.COM ", "senha-segura"));

		assertThat(usuario.getEmail()).isEqualTo("maria@exemplo.com");
	}

	@Test
	void senhaEGuardadaSomenteComoHash() {
		Usuario usuario = usuarioService.cadastrar(formulario("Maria Alves", "maria@exemplo.com", "senha-segura"));

		assertThat(usuario.getSenhaHash()).isNotEqualTo("senha-segura").startsWith("$2");
		assertThat(passwordEncoder.matches("senha-segura", usuario.getSenhaHash())).isTrue();
	}

	@Test
	void datasVemDoRelogioDaAplicacao() {
		Usuario usuario = usuarioService.cadastrar(formulario("Maria Alves", "maria@exemplo.com", "senha-segura"));

		// 15h em UTC = 12h em São Paulo.
		LocalDateTime esperado = LocalDateTime.of(2026, 12, 22, 12, 0);
		assertThat(usuario.getCriadoEm()).isEqualTo(esperado);
		assertThat(usuario.getAtualizadoEm()).isEqualTo(esperado);
	}

	@Test
	void emailRepetidoERecusadoMesmoComOutraGrafia() {
		when(usuarioRepository.existsByEmail("maria@exemplo.com")).thenReturn(true);

		assertThatThrownBy(
				() -> usuarioService.cadastrar(formulario("Outra Maria", "MARIA@exemplo.com", "senha-segura")))
				.isInstanceOf(EmailEmUsoException.class);

		verify(usuarioRepository, never()).save(any());
	}

	@Test
	void criarAdministradorGravaOPerfilAdministrador() {
		Usuario usuario = usuarioService.criarAdministrador("Ana Souza", "Ana@Exemplo.com", "senha-de-admin");

		assertThat(usuario.getPerfil()).isEqualTo(Perfil.ADMINISTRADOR);
		assertThat(usuario.getEmail()).isEqualTo("ana@exemplo.com");
		assertThat(passwordEncoder.matches("senha-de-admin", usuario.getSenhaHash())).isTrue();
	}
}
