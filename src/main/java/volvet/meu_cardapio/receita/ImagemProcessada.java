package volvet.meu_cardapio.receita;

/**
 * Resultado do ProcessadorDeImagem: a foto e a miniatura prontas para gravar.
 *
 * É um record: uma classe só de dados, em que o Java gera o construtor e os
 * métodos de leitura (foto(), miniatura()...).
 *
 * @param foto      JPEG para a página da receita
 * @param miniatura JPEG reduzido para as listas
 * @param largura   largura da foto, em pixels
 * @param altura    altura da foto, em pixels
 */
public record ImagemProcessada(byte[] foto, byte[] miniatura, int largura, int altura) {
}
