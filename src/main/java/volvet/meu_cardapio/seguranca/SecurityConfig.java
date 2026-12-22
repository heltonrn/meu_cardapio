package volvet.meu_cardapio.seguranca;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuração de segurança do Meu Cardápio.
 *
 * Regra principal: TUDO É NEGADO POR PADRÃO. Só entra sem login o que estiver
 * nas duas listas abaixo. Assim, uma rota nova já nasce protegida; para
 * torná-la pública é preciso vir aqui e liberar de propósito.
 *
 * Isso atende ao requisito de que nenhum conteúdo da comunidade (feed,
 * receitas, busca, perfis) seja visto por quem não está logado.
 *
 * - Login por formulário próprio (login.html), com os campos "email" e "senha".
 * O usuário é buscado no banco pelo UsuarioDetailsService, que o Spring
 * Security encontra sozinho por ser o único bean desse tipo.
 * - Tudo que começa com /admin exige o perfil ADMINISTRADOR. A regra já existe
 * antes das telas, para que nenhuma delas nasça aberta aos usuários comuns.
 * - CSRF ligado (padrão do Spring Security): todo formulário enviado por POST
 * precisa do token, que o Thymeleaf inclui sozinho quando o formulário usa
 * th:action.
 * - Senhas guardadas somente como hash BCrypt.
 */
@Configuration
public class SecurityConfig {

	/** Telas que o visitante pode abrir sem estar logado. */
	static final String[] ROTAS_PUBLICAS = { "/login", "/cadastro", "/esqueci-senha", "/error" };

	/** Arquivos de aparência (CSS, JavaScript e imagens da interface). */
	static final String[] ARQUIVOS_ESTATICOS = { "/css/**", "/js/**", "/img/**" };

	@Bean
	SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		http.authorizeHttpRequests(auth -> auth
				.requestMatchers(ROTAS_PUBLICAS).permitAll()
				.requestMatchers(ARQUIVOS_ESTATICOS).permitAll()
				.requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
				// Todo o resto exige login.
				.anyRequest().authenticated())

				.formLogin(form -> form
						.loginPage("/login")
						.loginProcessingUrl("/login")
						.usernameParameter("email")
						.passwordParameter("senha")
						// true = depois do login, sempre vai para o feed.
						.defaultSuccessUrl("/", true)
						.failureUrl("/login?erro")
						.permitAll())

				.logout(logout -> logout
						.logoutUrl("/logout")
						.logoutSuccessUrl("/login?saiu")
						.permitAll());

		return http.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
