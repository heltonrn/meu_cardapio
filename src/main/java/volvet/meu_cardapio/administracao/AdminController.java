package volvet.meu_cardapio.administracao;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Página inicial da área administrativa: só um índice com os cadastros de
 * referência. Cada cadastro tem o seu próprio controller, no pacote do seu
 * domínio (ingrediente, categoria...).
 *
 * O acesso é restrito ao perfil ADMINISTRADOR pela SecurityConfig (/admin/**).
 */
@Controller
public class AdminController {

	@GetMapping("/admin")
	public String inicio() {
		return "admin/inicio";
	}
}
