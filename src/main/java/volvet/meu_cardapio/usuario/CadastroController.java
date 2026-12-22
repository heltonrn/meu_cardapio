package volvet.meu_cardapio.usuario;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import jakarta.validation.Valid;

/**
 * Cadastro público de usuários (rota liberada na SecurityConfig).
 *
 * O controller não tem regra de negócio: recebe o formulário, pede a validação
 * (@Valid), chama o serviço e escolhe a próxima tela.
 */
@Controller
public class CadastroController {

	private final UsuarioService usuarioService;

	public CadastroController(UsuarioService usuarioService) {
		this.usuarioService = usuarioService;
	}

	@GetMapping("/cadastro")
	public String exibirFormulario(@AuthenticationPrincipal UserDetails usuarioLogado, Model model) {
		if (usuarioLogado != null) {
			return "redirect:/";
		}
		model.addAttribute("formulario", new CadastroFormulario());
		return "cadastro";
	}

	/**
	 * O BindingResult precisa vir logo depois do parâmetro validado: é nele que o
	 * Spring guarda os erros, em vez de lançar uma exceção.
	 */
	@PostMapping("/cadastro")
	public String cadastrar(@Valid @ModelAttribute("formulario") CadastroFormulario formulario,
			BindingResult erros) {
		if (erros.hasErrors()) {
			return "cadastro";
		}
		try {
			usuarioService.cadastrar(formulario);
		} catch (EmailEmUsoException e) {
			erros.rejectValue("email", "email.emUso", e.getMessage());
			return "cadastro";
		}
		// Redirecionar depois do POST evita cadastro repetido se a pessoa atualizar a página.
		return "redirect:/login?cadastrado";
	}
}
