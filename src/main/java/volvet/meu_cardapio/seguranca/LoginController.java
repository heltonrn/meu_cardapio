package volvet.meu_cardapio.seguranca;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Tela de login.
 *
 * Aqui só se exibe a tela. Conferir o e-mail e a senha é trabalho do Spring
 * Security, configurado em SecurityConfig: é ele quem recebe o POST /login.
 *
 * Quem já está logado não vê o formulário de novo: vai direto para o feed.
 */
@Controller
public class LoginController {

	@GetMapping("/login")
	public String exibirTelaDeLogin(@AuthenticationPrincipal UserDetails usuarioLogado) {
		return usuarioLogado != null ? "redirect:/" : "login";
	}
}
