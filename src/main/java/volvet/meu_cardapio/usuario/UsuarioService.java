package volvet.meu_cardapio.usuario;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras de negócio dos usuários.
 *
 * O controller só recebe a requisição e devolve a tela; quem decide o que pode
 * e o que não pode é esta classe. Por isso as regras valem para qualquer
 * caminho de entrada (tela de cadastro, criação do administrador inicial).
 */
@Service
public class UsuarioService {

	private final UsuarioRepository usuarioRepository;
	private final UsuarioMapper usuarioMapper;
	private final PasswordEncoder passwordEncoder;
	private final Clock clock;

	public UsuarioService(UsuarioRepository usuarioRepository, UsuarioMapper usuarioMapper,
			PasswordEncoder passwordEncoder, Clock clock) {
		this.usuarioRepository = usuarioRepository;
		this.usuarioMapper = usuarioMapper;
		this.passwordEncoder = passwordEncoder;
		this.clock = clock;
	}

	/**
	 * Cadastro público: cria sempre um usuário comum.
	 *
	 * @throws EmailEmUsoException se já houver uma conta com o e-mail
	 */
	@Transactional
	public Usuario cadastrar(CadastroFormulario formulario) {
		Usuario usuario = usuarioMapper.paraEntidade(formulario);
		return gravarNovo(usuario, formulario.getSenha(), Perfil.USUARIO);
	}

	/**
	 * Cria um administrador. Não é chamado por nenhuma tela: só pela rotina de
	 * inicialização (seguranca.AdministradorInicial).
	 *
	 * @throws EmailEmUsoException se já houver uma conta com o e-mail
	 */
	@Transactional
	public Usuario criarAdministrador(String nome, String email, String senha) {
		Usuario usuario = new Usuario();
		usuario.setNome(nome);
		usuario.setEmail(email);
		return gravarNovo(usuario, senha, Perfil.ADMINISTRADOR);
	}

	@Transactional(readOnly = true)
	public boolean existeAdministrador() {
		return usuarioRepository.existsByPerfil(Perfil.ADMINISTRADOR);
	}

	/**
	 * Deixa o e-mail no formato em que ele é gravado e pesquisado: sem espaços
	 * nas pontas e em minúsculas. Assim "Maria@Exemplo.com " e
	 * "maria@exemplo.com" são a mesma conta.
	 */
	public static String normalizarEmail(String email) {
		return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
	}

	private Usuario gravarNovo(Usuario usuario, String senha, Perfil perfil) {
		String email = normalizarEmail(usuario.getEmail());
		if (usuarioRepository.existsByEmail(email)) {
			throw new EmailEmUsoException();
		}

		LocalDateTime agora = LocalDateTime.now(clock);
		usuario.setNome(usuario.getNome().strip());
		usuario.setEmail(email);
		usuario.setSenhaHash(passwordEncoder.encode(senha));
		usuario.setPerfil(perfil);
		usuario.setAtivo(true);
		usuario.setCriadoEm(agora);
		usuario.setAtualizadoEm(agora);
		return usuarioRepository.save(usuario);
	}
}
