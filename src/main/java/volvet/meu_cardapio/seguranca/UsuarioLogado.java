package volvet.meu_cardapio.seguranca;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import volvet.meu_cardapio.compartilhado.Iniciais;
import volvet.meu_cardapio.usuario.Perfil;
import volvet.meu_cardapio.usuario.Usuario;

/**
 * O usuário que está logado, do jeito que o Spring Security entende.
 *
 * Este objeto fica guardado na sessão enquanto a pessoa navega. Por isso ele
 * copia só os dados necessários da entidade Usuario, em vez de guardar a
 * entidade inteira: os valores não mudam depois de criados e nenhum deles
 * depende de uma conexão aberta com o banco.
 *
 * Nas telas, ele é o "principal": sec:authentication="principal.nome".
 * Nos controllers: @AuthenticationPrincipal UsuarioLogado usuarioLogado.
 */
public class UsuarioLogado implements UserDetails {

	private static final long serialVersionUID = 1L;

	private final Long id;
	private final String nome;
	private final String email;
	private final String senhaHash;
	private final Perfil perfil;
	private final boolean ativo;

	public UsuarioLogado(Usuario usuario) {
		this.id = usuario.getId();
		this.nome = usuario.getNome();
		this.email = usuario.getEmail();
		this.senhaHash = usuario.getSenhaHash();
		this.perfil = usuario.getPerfil();
		this.ativo = usuario.isAtivo();
	}

	public Long getId() {
		return id;
	}

	public String getNome() {
		return nome;
	}

	public Perfil getPerfil() {
		return perfil;
	}

	public boolean isAdministrador() {
		return perfil == Perfil.ADMINISTRADOR;
	}

	/**
	 * Iniciais para o avatar: a primeira letra do primeiro nome e a do último
	 * ("Maria Clara Alves" vira "MA"; "Rafael" vira "R").
	 */
	public String getIniciais() {
		return Iniciais.de(nome);
	}

	// ------------------------------------------------------------------ contrato do Spring Security

	/** O Spring Security espera o perfil com o prefixo ROLE_ (hasRole("ADMINISTRADOR")). */
	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of(new SimpleGrantedAuthority("ROLE_" + perfil.name()));
	}

	@Override
	public String getPassword() {
		return senhaHash;
	}

	/** No Meu Cardápio, o "nome de usuário" do login é o e-mail. */
	@Override
	public String getUsername() {
		return email;
	}

	/** Conta desativada não entra. */
	@Override
	public boolean isEnabled() {
		return ativo;
	}
}
