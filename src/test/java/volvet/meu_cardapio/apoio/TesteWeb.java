package volvet.meu_cardapio.apoio;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import volvet.meu_cardapio.seguranca.SecurityConfig;
import volvet.meu_cardapio.seguranca.UsuarioDetailsService;
import volvet.meu_cardapio.usuario.UsuarioRepository;

/**
 * Preparação comum dos testes web. Usar junto com @WebMvcTest(Controller.class).
 *
 * O @WebMvcTest sobe só a parte web (controllers e telas), sem banco e sem as
 * classes de configuração do projeto. Esta anotação completa o que falta:
 *
 * - carrega a SecurityConfig de verdade, para o teste valer para as regras
 * reais de acesso (rotas públicas, login, CSRF);
 * - carrega o UsuarioDetailsService de verdade, que a SecurityConfig usa no
 * login;
 * - simula o UsuarioRepository (não há banco neste tipo de teste). Sem
 * configurar nada, ele não encontra nenhum usuário.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import({ SecurityConfig.class, UsuarioDetailsService.class })
@MockitoBean(types = { UsuarioRepository.class })
public @interface TesteWeb {
}
