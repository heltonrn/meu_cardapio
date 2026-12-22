package volvet.meu_cardapio.caracteristica;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import volvet.meu_cardapio.compartilhado.excecao.NomeEmUsoException;
import volvet.meu_cardapio.compartilhado.web.Paginacao;

/**
 * Telas do administrador para características alimentares.
 *
 * Tudo que começa com /admin exige o perfil ADMINISTRADOR (regra na
 * SecurityConfig), então este controller não precisa conferir o perfil.
 *
 * Depois de todo POST que dá certo há um redirecionamento, com a mensagem de
 * sucesso em um "flash attribute": ela sobrevive ao redirecionamento e some
 * sozinha depois de exibida.
 */
@Controller
@RequestMapping("/admin/caracteristicas")
public class CaracteristicaAlimentarAdminController {

	private static final String URL = "/admin/caracteristicas";
	private static final String TELA_LISTA = "admin/caracteristicas/lista";
	private static final String TELA_FORMULARIO = "admin/caracteristicas/form";

	private final CaracteristicaAlimentarService service;

	public CaracteristicaAlimentarAdminController(CaracteristicaAlimentarService service) {
		this.service = service;
	}

	/**
	 * O número da página chega como texto: se alguém editar o endereço e
	 * escrever algo que não é número, a lista abre na primeira página, em vez
	 * de mostrar uma tela de erro (ver Paginacao.numero).
	 */
	@GetMapping
	public String listar(@RequestParam(defaultValue = "") String busca,
			@RequestParam(name = "pagina", required = false) String numeroDaPagina, Model model) {
		model.addAttribute("pagina", service.listar(busca, Paginacao.numero(numeroDaPagina)));
		model.addAttribute("busca", busca);
		return TELA_LISTA;
	}

	@GetMapping("/novo")
	public String novo(Model model) {
		model.addAttribute("formulario", new CaracteristicaAlimentarFormulario());
		return formulario(model, null, "Nova característica alimentar");
	}

	@PostMapping
	public String cadastrar(@Valid @ModelAttribute("formulario") CaracteristicaAlimentarFormulario formulario, BindingResult erros,
			Model model, RedirectAttributes redirecionamento) {
		if (erros.hasErrors()) {
			return formulario(model, null, "Nova característica alimentar");
		}
		try {
			service.cadastrar(formulario);
		} catch (NomeEmUsoException e) {
			erros.rejectValue("nome", "nome.emUso", e.getMessage());
			return formulario(model, null, "Nova característica alimentar");
		}
		redirecionamento.addFlashAttribute("mensagem", "Característica alimentar cadastrada.");
		return "redirect:" + URL;
	}

	@GetMapping("/{id}/editar")
	public String editar(@PathVariable Long id, Model model) {
		model.addAttribute("formulario", service.formularioDe(id));
		return formulario(model, id, "Editar característica alimentar");
	}

	@PostMapping("/{id}")
	public String salvarEdicao(@PathVariable Long id,
			@Valid @ModelAttribute("formulario") CaracteristicaAlimentarFormulario formulario, BindingResult erros, Model model,
			RedirectAttributes redirecionamento) {
		if (erros.hasErrors()) {
			return formulario(model, id, "Editar característica alimentar");
		}
		try {
			service.editar(id, formulario);
		} catch (NomeEmUsoException e) {
			erros.rejectValue("nome", "nome.emUso", e.getMessage());
			return formulario(model, id, "Editar característica alimentar");
		}
		redirecionamento.addFlashAttribute("mensagem", "Característica alimentar atualizada.");
		return "redirect:" + URL;
	}

	@PostMapping("/{id}/situacao")
	public String alterarSituacao(@PathVariable Long id, @RequestParam boolean ativo,
			RedirectAttributes redirecionamento) {
		service.alterarSituacao(id, ativo);
		redirecionamento.addFlashAttribute("mensagem", ativo ? "Característica alimentar ativada." : "Característica alimentar inativada.");
		return "redirect:" + URL;
	}

	/**
	 * Os dois caminhos (novo e editar) usam a mesma tela. Sem id, é um cadastro
	 * novo; com id, é a edição daquele registro, e a tela mostra o id (somente
	 * leitura) e envia o formulário para o endereço dele.
	 */
	private static String formulario(Model model, Long id, String titulo) {
		model.addAttribute("idRegistro", id);
		model.addAttribute("acao", id == null ? URL : URL + "/" + id);
		model.addAttribute("tituloPagina", titulo);
		return TELA_FORMULARIO;
	}
}
