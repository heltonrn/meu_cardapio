package volvet.meu_cardapio.receita;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
import volvet.meu_cardapio.compartilhado.excecao.RegraDeNegocioException;
import volvet.meu_cardapio.compartilhado.web.Paginacao;
import volvet.meu_cardapio.seguranca.UsuarioLogado;

/**
 * Telas de receita para qualquer usuário logado: publicar, ver, editar e
 * excluir as próprias receitas.
 *
 * O controller não decide quem pode editar ou ver o quê: ele informa ao
 * ReceitaService quem está logado, e o serviço aplica as regras. Por isso
 * elas valem mesmo que alguém digite o endereço direto no navegador.
 *
 * O formulário de receita tem dois botões de envio. "Mais linhas" manda o
 * parâmetro maisLinhas, e a tela só volta com mais linhas de ingrediente, sem
 * validar nem gravar. "Publicar"/"Salvar" não manda esse parâmetro. O Spring
 * escolhe o método pelo atributo params de cada @PostMapping.
 */
@Controller
@RequestMapping("/receitas")
public class ReceitaController {

	/** Linhas de ingrediente em branco ao abrir o formulário de uma receita nova. */
	private static final int LINHAS_INICIAIS = 5;

	/** Linhas acrescentadas pelo botão "Mais linhas" e ao abrir a edição. */
	private static final int LINHAS_A_MAIS = 3;

	private static final String TELA_FORMULARIO = "receitas/form";

	private final ReceitaService receitaService;
	private final FotoReceitaService fotoService;

	public ReceitaController(ReceitaService receitaService, FotoReceitaService fotoService) {
		this.receitaService = receitaService;
		this.fotoService = fotoService;
	}

	// ------------------------------------------------------------------ consultar

	@GetMapping("/minhas")
	public String minhas(@RequestParam(name = "pagina", required = false) String numeroDaPagina,
			@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
		model.addAttribute("pagina", receitaService.minhas(usuario.getId(), Paginacao.numero(numeroDaPagina)));
		return "receitas/minhas";
	}

	@GetMapping("/{id}")
	public String detalhe(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario, Model model) {
		model.addAttribute("receita", receitaService.detalhar(id, usuario.getId(), usuario.isAdministrador()));
		// A versão da foto (ou null, se não houver foto) entra no endereço da imagem.
		model.addAttribute("fotoVersao", fotoService.versao(id).orElse(null));
		model.addAttribute("fotoTamanhoMaximoMb", fotoService.getTamanhoMaximoMb());
		return "receitas/detalhe";
	}

	// ------------------------------------------------------------------ publicar

	@GetMapping("/nova")
	public String nova(Model model) {
		ReceitaFormulario formulario = new ReceitaFormulario();
		formulario.acrescentarLinhas(LINHAS_INICIAIS);
		model.addAttribute("formulario", formulario);
		return formulario(model, null);
	}

	@PostMapping(params = "maisLinhas")
	public String maisLinhasNaNova(@ModelAttribute("formulario") ReceitaFormulario formulario, BindingResult erros,
			Model model) {
		formulario.acrescentarLinhas(LINHAS_A_MAIS);
		return formulario(model, null);
	}

	@PostMapping(params = "!maisLinhas")
	public String publicar(@Valid @ModelAttribute("formulario") ReceitaFormulario formulario, BindingResult erros,
			@AuthenticationPrincipal UsuarioLogado usuario, Model model, RedirectAttributes redirecionamento) {
		if (erros.hasErrors()) {
			return formulario(model, null);
		}
		Receita receita;
		try {
			receita = receitaService.publicar(formulario, usuario.getId());
		} catch (RegraDeNegocioException e) {
			// reject (sem nome de campo) cria um erro geral, mostrado no topo do formulário.
			erros.reject("regra", e.getMessage());
			return formulario(model, null);
		}
		redirecionamento.addFlashAttribute("mensagem", "Receita publicada.");
		return "redirect:/receitas/" + receita.getId();
	}

	// ------------------------------------------------------------------ editar e excluir

	@GetMapping("/{id}/editar")
	public String editar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario, Model model) {
		ReceitaFormulario formulario = receitaService.formularioDe(id, usuario.getId());
		formulario.acrescentarLinhas(LINHAS_A_MAIS);
		model.addAttribute("formulario", formulario);
		return formulario(model, id);
	}

	@PostMapping(path = "/{id}", params = "maisLinhas")
	public String maisLinhasNaEdicao(@PathVariable Long id,
			@ModelAttribute("formulario") ReceitaFormulario formulario, BindingResult erros,
			@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
		// Confere se quem está editando é o autor antes de mostrar a tela de novo.
		receitaService.formularioDe(id, usuario.getId());
		formulario.acrescentarLinhas(LINHAS_A_MAIS);
		return formulario(model, id);
	}

	@PostMapping(path = "/{id}", params = "!maisLinhas")
	public String salvarEdicao(@PathVariable Long id,
			@Valid @ModelAttribute("formulario") ReceitaFormulario formulario, BindingResult erros,
			@AuthenticationPrincipal UsuarioLogado usuario, Model model, RedirectAttributes redirecionamento) {
		if (erros.hasErrors()) {
			receitaService.formularioDe(id, usuario.getId());
			return formulario(model, id);
		}
		try {
			receitaService.editar(id, formulario, usuario.getId());
		} catch (RegraDeNegocioException e) {
			erros.reject("regra", e.getMessage());
			return formulario(model, id);
		}
		redirecionamento.addFlashAttribute("mensagem", "Receita atualizada.");
		return "redirect:/receitas/" + id;
	}

	/**
	 * Exclui a receita e volta para a tela de onde o pedido saiu.
	 *
	 * @param origem nome da tela de origem ("feed", "explorar" ou "autor"),
	 *               enviado pelo cartão da receita; pode não vir
	 */
	@PostMapping("/{id}/excluir")
	public String excluir(@PathVariable Long id, @RequestParam(required = false) String origem,
			@AuthenticationPrincipal UsuarioLogado usuario, RedirectAttributes redirecionamento) {
		receitaService.excluir(id, usuario.getId());
		redirecionamento.addFlashAttribute("mensagem", "Receita excluída.");
		return "redirect:" + destinoAposExcluir(origem, usuario.getId());
	}

	/**
	 * Para onde ir depois de excluir.
	 *
	 * O formulário manda só o NOME da tela, e o endereço é escolhido aqui, em
	 * uma lista fechada. Se o formulário mandasse o endereço pronto, alguém
	 * poderia montar um link que, depois da exclusão, levasse o usuário a um
	 * site de fora (falha conhecida como "redirecionamento aberto"). Qualquer
	 * valor desconhecido cai no destino padrão.
	 */
	private static String destinoAposExcluir(String origem, Long usuarioId) {
		if (origem == null) {
			return "/receitas/minhas";
		}
		return switch (origem) {
			case "feed" -> "/";
			case "explorar" -> "/explorar";
			// Só o autor exclui, então a página de autor em questão é a dele mesmo.
			case "autor" -> "/autores/" + usuarioId;
			default -> "/receitas/minhas";
		};
	}

	/**
	 * Prepara a tela do formulário. Sem id, é uma receita nova; com id, é a
	 * edição daquela receita.
	 */
	private String formulario(Model model, Long id) {
		model.addAttribute("idReceita", id);
		model.addAttribute("acao", id == null ? "/receitas" : "/receitas/" + id);
		model.addAttribute("tituloPagina", id == null ? "Nova receita" : "Editar receita");
		model.addAttribute("opcoes", receitaService.opcoes(id));
		model.addAttribute("dificuldades", Dificuldade.values());
		return TELA_FORMULARIO;
	}
}
