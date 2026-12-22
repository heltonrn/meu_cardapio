package volvet.meu_cardapio.receita;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentar;
import volvet.meu_cardapio.categoria.Categoria;
import volvet.meu_cardapio.ocasiao.Ocasiao;
import volvet.meu_cardapio.usuario.Usuario;

/**
 * Receita publicada por um usuário (tabelas criadas na migração V4).
 *
 * Relacionamentos:
 * - autor e categoria: muitas receitas para um (@ManyToOne);
 * - ingredientes: uma receita tem vários itens (@OneToMany), em ordem;
 * - características e ocasiões: muitos para muitos (@ManyToMany), por meio
 * das tabelas de ligação receita_caracteristica e receita_ocasiao.
 *
 * Todos são LAZY: o Hibernate só busca o relacionamento quando ele é usado.
 * Quem precisa da receita com os ingredientes usa
 * ReceitaRepository.buscarCompleta, que os traz na mesma consulta e evita o
 * problema das "N+1 consultas".
 */
@Entity
@Table(name = "receita")
@Getter
@Setter
@NoArgsConstructor
public class Receita {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 120)
	private String titulo;

	@Column(length = 500)
	private String descricao;

	@Column(name = "modo_preparo", nullable = false, length = 10000)
	private String modoPreparo;

	@Column(name = "tempo_preparo_minutos", nullable = false)
	private Integer tempoPreparoMinutos;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Dificuldade dificuldade;

	/** Número de porções. É a base do conversor de porções. */
	@Column(name = "rendimento_porcoes", nullable = false)
	private Integer rendimentoPorcoes;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private SituacaoReceita situacao;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "autor_id", nullable = false)
	private Usuario autor;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "categoria_id", nullable = false)
	private Categoria categoria;

	/**
	 * Itens da lista de ingredientes, na ordem escolhida pelo autor.
	 *
	 * cascade = ALL: salvar a receita salva os itens.
	 * orphanRemoval = true: tirar um item desta lista apaga a linha dele no banco.
	 */
	@OneToMany(mappedBy = "receita", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("ordem")
	private List<ReceitaIngrediente> ingredientes = new ArrayList<>();

	@ManyToMany
	@JoinTable(name = "receita_caracteristica", joinColumns = @JoinColumn(name = "receita_id"),
			inverseJoinColumns = @JoinColumn(name = "caracteristica_alimentar_id"))
	private Set<CaracteristicaAlimentar> caracteristicas = new LinkedHashSet<>();

	@ManyToMany
	@JoinTable(name = "receita_ocasiao", joinColumns = @JoinColumn(name = "receita_id"),
			inverseJoinColumns = @JoinColumn(name = "ocasiao_id"))
	private Set<Ocasiao> ocasioes = new LinkedHashSet<>();

	@Column(name = "publicada_em", nullable = false)
	private LocalDateTime publicadaEm;

	@Column(name = "criado_em", nullable = false)
	private LocalDateTime criadoEm;

	@Column(name = "atualizado_em", nullable = false)
	private LocalDateTime atualizadoEm;

	public boolean isOculta() {
		return situacao == SituacaoReceita.OCULTA;
	}
}
