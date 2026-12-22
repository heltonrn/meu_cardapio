package volvet.meu_cardapio.seguranca;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import volvet.meu_cardapio.usuario.UsuarioRepository;
import volvet.meu_cardapio.usuario.UsuarioService;

/**
 * Busca o usuário no banco na hora do login.
 *
 * O Spring Security chama este método com o e-mail digitado; depois ele mesmo
 * confere a senha (comparando com o hash) e se a conta está ativa. Aqui não se
 * compara senha nenhuma.
 */
@Service
public class UsuarioDetailsService implements UserDetailsService {

	private final UsuarioRepository usuarioRepository;

	public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
		this.usuarioRepository = usuarioRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
		return usuarioRepository.findByEmail(UsuarioService.normalizarEmail(email))
				.map(UsuarioLogado::new)
				.orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado"));
	}
}
