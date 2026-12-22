package volvet.meu_cardapio.usuario;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acesso à tabela usuario.
 *
 * Não há implementação escrita à mão: o Spring Data cria as consultas a partir
 * do nome de cada método (findByEmail vira "... WHERE email = ?").
 *
 * Os métodos esperam o e-mail já normalizado (minúsculas, sem espaços nas
 * pontas), que é como ele está gravado.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	Optional<Usuario> findByEmail(String email);

	boolean existsByEmail(String email);

	boolean existsByPerfil(Perfil perfil);
}
