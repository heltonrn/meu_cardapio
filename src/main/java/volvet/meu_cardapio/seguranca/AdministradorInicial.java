package volvet.meu_cardapio.seguranca;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import volvet.meu_cardapio.usuario.CadastroFormulario;
import volvet.meu_cardapio.usuario.EmailEmUsoException;
import volvet.meu_cardapio.usuario.UsuarioService;

/**
 * Cria o primeiro administrador quando a aplicação sobe.
 *
 * O cadastro público só cria usuários comuns, então o primeiro administrador
 * precisa nascer de outro jeito. Aqui ele vem da configuração de quem instala:
 *
 * meu-cardapio.admin-inicial.nome
 * meu-cardapio.admin-inicial.email
 * meu-cardapio.admin-inicial.senha
 *
 * Esses valores ficam no application-local.properties (que não vai para o
 * GitHub) ou em variáveis de ambiente. Não existe administrador com senha
 * padrão no código nem nas migrações.
 *
 * A rotina só age se ainda não houver NENHUM administrador. Depois que o
 * primeiro existe, as propriedades são ignoradas e podem ser apagadas.
 *
 * ApplicationRunner: o Spring chama o método run uma vez, logo depois de a
 * aplicação terminar de subir (as migrações do Flyway já rodaram).
 */
@Component
public class AdministradorInicial implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdministradorInicial.class);

	private final UsuarioService usuarioService;
	private final String nome;
	private final String email;
	private final String senha;

	public AdministradorInicial(UsuarioService usuarioService,
			@Value("${meu-cardapio.admin-inicial.nome:Administrador}") String nome,
			@Value("${meu-cardapio.admin-inicial.email:}") String email,
			@Value("${meu-cardapio.admin-inicial.senha:}") String senha) {
		this.usuarioService = usuarioService;
		this.nome = nome;
		this.email = email;
		this.senha = senha;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (usuarioService.existeAdministrador()) {
			return;
		}
		if (email.isBlank() || senha.isBlank()) {
			log.warn("Ainda não há administrador. Para criar o primeiro, informe "
					+ "meu-cardapio.admin-inicial.email e meu-cardapio.admin-inicial.senha "
					+ "no application-local.properties e suba a aplicação de novo.");
			return;
		}
		if (senha.length() < CadastroFormulario.SENHA_MINIMO || senha.length() > CadastroFormulario.SENHA_MAXIMO) {
			log.error("Administrador inicial NÃO criado: a senha deve ter de {} a {} caracteres.",
					CadastroFormulario.SENHA_MINIMO, CadastroFormulario.SENHA_MAXIMO);
			return;
		}
		try {
			usuarioService.criarAdministrador(nome, email, senha);
			// O e-mail e a senha não vão para o log.
			log.info("Administrador inicial criado.");
		} catch (EmailEmUsoException e) {
			log.error("Administrador inicial NÃO criado: o e-mail informado já pertence a um usuário comum.");
		}
	}
}
