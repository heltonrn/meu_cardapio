package volvet.meu_cardapio.receita;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acesso às receitas.
 *
 * @EntityGraph diz quais relacionamentos LAZY devem vir junto na consulta.
 * Sem ele, cada relacionamento usado depois dispararia uma consulta a mais
 * por receita (o problema das "N+1 consultas").
 */
public interface ReceitaRepository extends JpaRepository<Receita, Long>, JpaSpecificationExecutor<Receita> {

	/**
	 * A receita com o autor, a categoria e a lista de ingredientes (cada item já
	 * com o ingrediente e a unidade), em uma consulta só.
	 *
	 * As características e as ocasiões ficam de fora de propósito. Trazer duas
	 * ou mais coleções na mesma consulta multiplica as linhas do resultado
	 * (produto cartesiano): uma receita com 2 ocasiões e 3 ingredientes voltaria
	 * com 6 linhas, e a lista de ingredientes apareceria duplicada. Elas são
	 * carregadas depois, quando o serviço as usa, com uma consulta para cada.
	 */
	@EntityGraph(attributePaths = { "autor", "categoria", "ingredientes", "ingredientes.ingrediente",
			"ingredientes.unidadeMedida" })
	@Query("select r from Receita r where r.id = :id")
	Optional<Receita> buscarCompleta(@Param("id") Long id);

	/** "Minhas receitas": as do autor, da mais recente para a mais antiga. */
	@EntityGraph(attributePaths = { "autor", "categoria" })
	Page<Receita> findByAutorIdOrderByPublicadaEmDesc(Long autorId, Pageable paginacao);

	/** Todas as receitas (publicadas e ocultas), para a moderação. */
	@EntityGraph(attributePaths = { "autor", "categoria" })
	Page<Receita> findAllByOrderByPublicadaEmDesc(Pageable paginacao);

	/*
	 * As duas consultas abaixo servem às listas de cartões (feed, Explorar).
	 * Primeiro a lista busca uma página de receitas; depois, com os ids dessa
	 * página, busca de uma vez as ocasiões e as características de todas elas.
	 * São sempre duas consultas, tenha a página 1 ou 10 receitas, em vez de duas
	 * consultas por receita.
	 *
	 * Cada linha do resultado é um Object[]: {id da receita, nome, ordem} na
	 * primeira e {id da receita, nome} na segunda.
	 */

	@Query("select r.id, o.nome, o.ordem from Receita r join r.ocasioes o where r.id in :ids")
	List<Object[]> buscarOcasioesDas(@Param("ids") Collection<Long> ids);

	@Query("select r.id, c.nome from Receita r join r.caracteristicas c where r.id in :ids")
	List<Object[]> buscarCaracteristicasDas(@Param("ids") Collection<Long> ids);
}
