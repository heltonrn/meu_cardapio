package volvet.meu_cardapio.seguranca;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import volvet.meu_cardapio.apoio.DadosTeste;
import volvet.meu_cardapio.usuario.Perfil;
import volvet.meu_cardapio.usuario.Usuario;

/** O que o Spring Security e as telas enxergam do usuário logado. */
class UsuarioLogadoTest {

	@ParameterizedTest
	@CsvSource({ "Maria Clara Alves, MA", "rafael costa, RC", "Joana, J", "'  Ana   Souza  ', AS" })
	void iniciaisUsamOPrimeiroEOUltimoNome(String nome, String esperado) {
		Usuario usuario = DadosTeste.usuario(1L, Perfil.USUARIO);
		usuario.setNome(nome);

		assertThat(new UsuarioLogado(usuario).getIniciais()).isEqualTo(esperado);
	}

	@Test
	void perfilViraPermissaoComPrefixoRole() {
		UsuarioLogado administrador = DadosTeste.administradorLogado();

		assertThat(administrador.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMINISTRADOR");
	}

	@Test
	void loginUsaOEmailEContaInativaNaoEntra() {
		Usuario usuario = DadosTeste.usuario(1L, Perfil.USUARIO);
		usuario.setAtivo(false);
		UsuarioLogado logado = new UsuarioLogado(usuario);

		assertThat(logado.getUsername()).isEqualTo("pessoa1@exemplo.com");
		assertThat(logado.isEnabled()).isFalse();
	}
}
