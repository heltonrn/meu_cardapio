package volvet.meu_cardapio.apoio;

import java.time.LocalDateTime;

import volvet.meu_cardapio.seguranca.UsuarioLogado;
import volvet.meu_cardapio.usuario.Perfil;
import volvet.meu_cardapio.usuario.Usuario;

/**
 * Dados prontos para os testes, para cada teste não repetir a montagem das
 * entidades. Todos os nomes e e-mails são fictícios.
 *
 * Cada método devolve um objeto novo: um teste pode alterar o que recebeu sem
 * afetar os outros.
 */
public final class DadosTeste {

	/** Um texto qualquer no lugar do hash: estes testes não conferem senha. */
	public static final String SENHA_HASH = "hash-de-teste";

	public static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 22, 12, 0);

	private DadosTeste() {
	}

	/** Usuário ainda não gravado (sem id). */
	public static Usuario usuarioNovo(String email, Perfil perfil) {
		Usuario usuario = new Usuario();
		usuario.setNome("Maria Clara Alves");
		usuario.setEmail(email);
		usuario.setSenhaHash(SENHA_HASH);
		usuario.setPerfil(perfil);
		usuario.setAtivo(true);
		usuario.setCriadoEm(AGORA);
		usuario.setAtualizadoEm(AGORA);
		return usuario;
	}

	/** Usuário como se já estivesse no banco (com id). */
	public static Usuario usuario(long id, Perfil perfil) {
		Usuario usuario = usuarioNovo("pessoa" + id + "@exemplo.com", perfil);
		usuario.setId(id);
		return usuario;
	}

	/** Usuário comum logado, para usar com .with(user(...)) nos testes web. */
	public static UsuarioLogado usuarioComumLogado() {
		return new UsuarioLogado(usuario(1L, Perfil.USUARIO));
	}

	/** Administrador logado, para usar com .with(user(...)) nos testes web. */
	public static UsuarioLogado administradorLogado() {
		return new UsuarioLogado(usuario(2L, Perfil.ADMINISTRADOR));
	}
}
