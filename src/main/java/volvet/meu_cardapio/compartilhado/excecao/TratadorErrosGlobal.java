package volvet.meu_cardapio.compartilhado.excecao;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Tratamento de erros em um só lugar, para todas as telas.
 *
 * - Registro inexistente: ver RegistroNaoEncontradoException (responde 404
 * sozinha, pelo @ResponseStatus).
 * - Violação de integridade no banco (ex.: nome repetido que escapou da
 * validação da tela porque duas pessoas gravaram ao mesmo tempo): responde 409
 * e mostra a página de erro padrão, em vez de um erro 500.
 *
 * - Arquivo enviado maior que o limite do servidor
 * (spring.servlet.multipart.max-file-size): responde 413, e a página de erro
 * explica que o arquivo é grande demais.
 *
 * O usuário nunca vê detalhes internos: a página error.html mostra só o número
 * do erro e uma mensagem genérica. No log fica apenas o tipo da causa, porque a
 * mensagem do banco costuma trazer o valor repetido (um e-mail, por exemplo),
 * que não deve ir para o log.
 */
@ControllerAdvice
public class TratadorErrosGlobal {

	private static final Logger log = LoggerFactory.getLogger(TratadorErrosGlobal.class);

	/** Código HTTP 413: o conteúdo enviado é maior do que o servidor aceita. */
	private static final int ARQUIVO_GRANDE_DEMAIS = 413;

	@ExceptionHandler(DataIntegrityViolationException.class)
	public void conflitoDeDados(DataIntegrityViolationException e, HttpServletResponse resposta) throws IOException {
		log.warn("Violação de integridade ao gravar ({})", e.getMostSpecificCause().getClass().getSimpleName());
		resposta.sendError(HttpStatus.CONFLICT.value());
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public void arquivoGrandeDemais(HttpServletResponse resposta) throws IOException {
		resposta.sendError(ARQUIVO_GRANDE_DEMAIS);
	}
}
