package volvet.meu_cardapio.receita;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import volvet.meu_cardapio.compartilhado.web.Paginacao;

/**
 * Moderação de receitas: o administrador vê todas (publicadas e ocultas) e
 * pode ocultar ou reexibir cada uma. Ele não edita nem exclui receita de
 * outra pessoa.
 *
 * Tudo que começa com /admin exige o perfil ADMINISTRADOR (SecurityConfig).
 */
@Controller
@RequestMapping("/admin/receitas")
public class ReceitaAdminController {

	private final ReceitaService receitaService;

	public ReceitaAdminController(ReceitaService receitaService) {
		this.receitaService = receitaService;
	}

	@GetMapping
	public String listar(@RequestParam(name = "pagina", required = false) String numeroDaPagina, Model model) {
		model.addAttribute("pagina", receitaService.todas(Paginacao.numero(numeroDaPagina)));
		return "admin/receitas/lista";
	}

	/** O parâmetro situacao chega como texto (OCULTA ou PUBLICADA) e o Spring o converte para o enum. */
	@PostMapping("/{id}/situacao")
	public String alterarSituacao(@PathVariable Long id, @RequestParam SituacaoReceita situacao,
			RedirectAttributes redirecionamento) {
		receitaService.alterarSituacao(id, situacao);
		redirecionamento.addFlashAttribute("mensagem",
				situacao == SituacaoReceita.OCULTA ? "Receita ocultada." : "Receita reexibida.");
		return "redirect:/admin/receitas";
	}
}
