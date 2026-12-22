package volvet.meu_cardapio.receita;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;
import volvet.meu_cardapio.compartilhado.TextoNormalizado;

/**
 * Monta a consulta de receitas conforme os filtros preenchidos.
 *
 * Uma consulta escrita em texto (JPQL) é fixa. Aqui os filtros são opcionais e
 * combinam de muitas formas, então a consulta é construída em Java, pedaço por
 * pedaço, com a API de critérios do JPA: cada filtro preenchido acrescenta uma
 * condição (Predicate), e no fim todas são unidas com "e".
 *
 * O Spring Data chama isso de Specification. O repositório recebe a
 * Specification pronta e cuida da paginação.
 *
 * Os valores digitados pelo usuário entram como parâmetros da consulta, nunca
 * colados no texto do SQL; por isso não há risco de injeção de SQL.
 */
final class ReceitaEspecificacao {

	private ReceitaEspecificacao() {
	}

	/**
	 * Receitas que qualquer usuário logado pode ver (publicadas, de autores com a
	 * conta ativa) e que atendem aos filtros.
	 */
	static Specification<Receita> visiveisCom(FiltroReceitas filtro) {
		return (root, query, cb) -> {
			// A mesma Specification serve para duas consultas: a que busca a
			// página e a que conta o total. Na que busca, o autor e a categoria
			// vêm junto (fetch), para os cartões não dispararem uma consulta a
			// mais por receita. Na de contagem o resultado é um número, e o
			// fetch não se aplica.
			boolean contagem = query == null || Long.class.equals(query.getResultType())
					|| long.class.equals(query.getResultType());
			if (!contagem) {
				root.fetch("autor");
				root.fetch("categoria");
			}

			List<Predicate> condicoes = new ArrayList<>();
			condicoes.add(cb.equal(root.get("situacao"), SituacaoReceita.PUBLICADA));
			condicoes.add(cb.isTrue(root.get("autor").<Boolean>get("ativo")));

			String texto = TextoNormalizado.espacos(filtro.getTexto()).toLowerCase(Locale.ROOT);
			if (!texto.isEmpty()) {
				String padrao = "%" + escaparCuringas(texto) + "%";
				condicoes.add(cb.or(cb.like(cb.lower(root.<String>get("titulo")), padrao, '\\'),
						cb.like(cb.lower(root.<String>get("descricao")), padrao, '\\')));
			}
			if (filtro.getCategoriaId() != null) {
				condicoes.add(cb.equal(root.get("categoria").get("id"), filtro.getCategoriaId()));
			}
			if (filtro.getAutorId() != null) {
				condicoes.add(cb.equal(root.get("autor").get("id"), filtro.getAutorId()));
			}
			if (filtro.getDificuldade() != null) {
				condicoes.add(cb.equal(root.get("dificuldade"), filtro.getDificuldade()));
			}
			if (filtro.getTempoMaximo() != null && filtro.getTempoMaximo() > 0) {
				condicoes.add(cb.lessThanOrEqualTo(root.<Integer>get("tempoPreparoMinutos"), filtro.getTempoMaximo()));
			}
			// Cada join abaixo é com UM id específico, então acha no máximo uma
			// linha por receita: a receita não aparece repetida no resultado.
			if (filtro.getOcasiaoId() != null) {
				condicoes.add(cb.equal(root.join("ocasioes").get("id"), filtro.getOcasiaoId()));
			}
			// Um join para cada característica marcada: a receita precisa ter todas.
			if (filtro.getCaracteristicaIds() != null) {
				for (Long caracteristicaId : new LinkedHashSet<>(filtro.getCaracteristicaIds())) {
					if (caracteristicaId != null) {
						condicoes.add(cb.equal(root.join("caracteristicas").get("id"), caracteristicaId));
					}
				}
			}
			return cb.and(condicoes.toArray(new Predicate[0]));
		};
	}

	/**
	 * No LIKE, "%" e "_" são curingas. Se a pessoa digitar um deles, ele deve ser
	 * procurado como texto comum; a barra invertida na frente faz isso.
	 */
	private static String escaparCuringas(String texto) {
		return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}
}
