package volvet.meu_cardapio.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import volvet.meu_cardapio.apoio.DadosTeste;

/**
 * Teste de integração: usa o PostgreSQL de verdade (banco meu_cardapio_teste,
 * ver src/test/resources/application-teste.properties).
 *
 * Ele confere o que um teste com simulados não consegue conferir:
 * - a migração V1 roda e a entidade Usuario bate com a tabela (se não bater,
 * a aplicação nem sobe, por causa do ddl-auto=validate);
 * - as restrições do banco funcionam de verdade.
 *
 * @Transactional em teste: tudo o que o teste gravou é desfeito no final, e o
 * banco fica limpo para o próximo.
 */
@SpringBootTest
@ActiveProfiles("teste")
@Transactional
class UsuarioRepositoryIntegracaoTest {

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Test
	void gravaEEncontraPeloEmail() {
		usuarioRepository.saveAndFlush(DadosTeste.usuarioNovo("maria@exemplo.com", Perfil.USUARIO));

		assertThat(usuarioRepository.findByEmail("maria@exemplo.com")).hasValueSatisfying(usuario -> {
			assertThat(usuario.getId()).isNotNull();
			assertThat(usuario.getPerfil()).isEqualTo(Perfil.USUARIO);
			assertThat(usuario.isAtivo()).isTrue();
		});
		assertThat(usuarioRepository.existsByEmail("maria@exemplo.com")).isTrue();
		assertThat(usuarioRepository.existsByEmail("outra@exemplo.com")).isFalse();
	}

	@Test
	void existsByPerfilEnxergaOAdministrador() {
		usuarioRepository.saveAndFlush(DadosTeste.usuarioNovo("ana@exemplo.com", Perfil.ADMINISTRADOR));

		assertThat(usuarioRepository.existsByPerfil(Perfil.ADMINISTRADOR)).isTrue();
	}

	@Test
	void bancoRecusaDoisUsuariosComOMesmoEmail() {
		usuarioRepository.saveAndFlush(DadosTeste.usuarioNovo("maria@exemplo.com", Perfil.USUARIO));

		assertThatThrownBy(
				() -> usuarioRepository.saveAndFlush(DadosTeste.usuarioNovo("maria@exemplo.com", Perfil.USUARIO)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	/** A restrição CHECK protege a regra mesmo se alguém pular o UsuarioService. */
	@Test
	void bancoRecusaEmailQueNaoEstaNormalizado() {
		assertThatThrownBy(
				() -> usuarioRepository.saveAndFlush(DadosTeste.usuarioNovo("Maria@Exemplo.com", Perfil.USUARIO)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}
}
