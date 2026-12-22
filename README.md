# Meu Cardápio

O Meu Cardápio é uma rede social de receitas: as pessoas criam uma conta, publicam as suas receitas e descobrem o que a
comunidade está preparando.

**Projeto educativo, em desenvolvimento, com código disponível e gratuito para uso não comercial.** Idealizado por
Hélton Nunes, titular dos direitos autorais. Veja a seção [Licença](#licença).

## Finalidade Educativa

Este projeto existe para ensinar. A ideia é que estudantes de tecnologia baixem o código, vejam como um sistema é
estruturado do banco de dados até a tela e, principalmente, percebam a importância das **regras de negócio**.

Antes de usar, saiba que:

- **Não é um produto pronto.** Há funcionalidades planejadas que ainda não existem. Elas estão em
  [Limitações Conhecidas](#limitações-conhecidas) e muitas viraram [Exercícios Propostos](#exercícios-propostos).
- **Não é um projeto comercial.** Ele não está à venda e não foi pensado para ser vendido.
- **Não tem garantia nem suporte.** O código é oferecido como está.
- **Não foi preparado para produção.** Publicar uma instância na internet exige cuidados que este repositório não cobre.

As escolhas técnicas seguem o mesmo critério: entre duas soluções equivalentes, ficou a mais fácil de entender. Por isso o
código é bastante comentado, em português, explicando o porquê de cada decisão.

Se você está estudando, comece por [Para Estudantes: Aprenda com as Regras de Negócio](#para-estudantes-aprenda-com-as-regras-de-negócio).

## Uso de Inteligência Artificial

Este projeto foi desenvolvido com o apoio de ferramentas de inteligência artificial, usadas para agilizar o trabalho:
escrever código, testes e documentação.

As decisões são do autor. Foi ele quem definiu os requisitos e as regras de negócio, escolheu entre as alternativas
propostas, autorizou cada etapa, executou os testes e avaliou o resultado nas telas.

Para quem está estudando, fica o recado: a IA acelera a escrita, mas não substitui o entendimento. Quem não sabe explicar
a regra não consegue pedir o código certo nem perceber quando ele veio errado. Por isso este material insiste nas regras
de negócio e nos testes. Código gerado por IA pode conter erros e precisa ser lido, testado e questionado como qualquer
outro.

## Para Quem É

| Perfil | O que faz |
| --- | --- |
| **Usuário** | Cria a própria conta, publica receitas, edita e exclui as suas e explora as receitas da comunidade |
| **Administrador** | Mantém os cadastros de apoio (categorias, ingredientes, unidades, ocasiões e características) e modera as receitas |

Quem ainda não entrou no sistema só vê as telas de login e de cadastro. Nenhuma receita é exibida a visitantes.

## Funcionalidades

- **Conta:** cadastro livre, login e logout. A senha é guardada somente como hash.
- **Receitas:** título, descrição, categoria, ocasiões, características alimentares, tempo, dificuldade, rendimento,
  ingredientes com quantidade e unidade, modo de preparo em texto livre e uma foto.
- **Feed:** as receitas publicadas, da mais recente para a mais antiga, em cartões.
- **Explorar:** busca por texto e filtros por categoria, ocasião, características, dificuldade e tempo de preparo.
- **Página do autor:** as receitas publicadas por uma pessoa.
- **Administração:** cadastros de apoio com busca, paginação, ativação e inativação, além da moderação de receitas
  (ocultar e reexibir).

## Para Estudantes: Aprenda com as Regras de Negócio

Regra de negócio é uma decisão sobre **como o sistema deve se comportar** para atender às pessoas que o usam. "Gravar a
receita no banco" é técnica. "Só o autor pode editar a receita" é regra de negócio.

A tecnologia pode mudar, e a regra continua valendo. Por isso, antes de programar, vale perguntar: o que pode acontecer,
quem pode fazer, quando não pode e por quê?

Estas são cinco regras do Meu Cardápio. Tente responder à pergunta de cada uma antes de abrir o código.

### 1. Visitante Não Vê Nada da Comunidade

- **A regra:** sem login, só existem as telas de entrada e de cadastro. Qualquer outro endereço leva ao login.
- **Por que existe:** o conteúdo pertence a quem participa da comunidade.
- **Onde está:** [SecurityConfig](src/main/java/volvet/meu_cardapio/seguranca/SecurityConfig.java). Repare que a regra é
  "tudo é proibido, menos o que foi liberado", e não o contrário.
- **Para pensar:** o que acontece com uma tela nova se o programador esquecer de configurar a segurança dela? Em qual dos
  dois modelos o esquecimento é menos grave?

### 2. Só o Autor Altera a Própria Receita

- **A regra:** editar e excluir são ações do autor. Nem o administrador edita a receita de outra pessoa.
- **Por que existe:** a receita é de quem a publicou.
- **Onde está:** método `buscarDoAutor`, em [ReceitaService](src/main/java/volvet/meu_cardapio/receita/ReceitaService.java).
- **Para pensar:** o menu "···" do cartão só aparece para o autor. Isso basta para proteger a receita? O que acontece se
  outra pessoa digitar o endereço de edição direto no navegador?

### 3. Ingredientes Vêm de um Catálogo

- **A regra:** o usuário escolhe ingredientes cadastrados pelo administrador; ele não cria ingredientes. Um ingrediente
  inativado não entra em receitas novas, mas continua valendo nas receitas que já o usavam.
- **Por que existe:** com um catálogo, "ovo", "Ovo" e "ovos" não viram três ingredientes diferentes, e a busca funciona.
- **Onde está:** método `itensEscolhidos`, em [ReceitaService](src/main/java/volvet/meu_cardapio/receita/ReceitaService.java).
- **Para pensar:** por que inativar em vez de apagar? O que aconteceria com as receitas antigas se o ingrediente fosse
  apagado?

### 4. Receita Oculta Não Some, Só Deixa de Aparecer

- **A regra:** o administrador pode ocultar uma receita. Ela sai do feed e da busca, mas o autor continua vendo, e o
  administrador pode reexibir.
- **Por que existe:** moderar não é destruir. Um engano pode ser desfeito.
- **Onde está:** método `alterarSituacao`, em [ReceitaService](src/main/java/volvet/meu_cardapio/receita/ReceitaService.java),
  e [ReceitaEspecificacao](src/main/java/volvet/meu_cardapio/receita/ReceitaEspecificacao.java), que monta a consulta do feed.
- **Para pensar:** para os outros usuários, a receita oculta responde "não encontrada", e não "acesso negado". Por que essa
  resposta é mais segura?

### 5. A Foto É Conferida pelo Conteúdo

- **A regra:** cada receita tem no máximo uma foto, em JPEG ou PNG, com limite de tamanho. O sistema confere o conteúdo do
  arquivo, e não a extensão, e grava uma versão regravada por ele mesmo.
- **Por que existe:** qualquer arquivo pode ser renomeado para `.jpg`. Arquivo enviado por usuário nunca é confiável.
- **Onde está:** [FotoReceitaService](src/main/java/volvet/meu_cardapio/receita/FotoReceitaService.java) e
  [ProcessadorDeImagem](src/main/java/volvet/meu_cardapio/receita/ProcessadorDeImagem.java).
- **Para pensar:** o tamanho do arquivo é conferido antes de a imagem ser aberta. Por que essa ordem importa?

### Cada Regra Tem um Teste

Um teste é a prova de que a regra vale, inclusive quando alguém tenta quebrá-la. Os nomes dos testes já contam a regra:

| Regra | Teste |
| --- | --- |
| Visitante vai para o login em qualquer rota protegida | `visitanteVaiParaOLoginEmQualquerOutraRota`, em [SegurancaRotasWebTest](src/test/java/volvet/meu_cardapio/seguranca/SegurancaRotasWebTest.java) |
| Usuário comum não entra na área administrativa | `usuarioComumNaoEntraNaAreaAdministrativa`, no mesmo arquivo |
| Só o autor edita e exclui | `outraPessoaNaoEditaNemExcluiNemAbreOFormulario`, em [ReceitaServiceTest](src/test/java/volvet/meu_cardapio/receita/ReceitaServiceTest.java) |
| Ingrediente inativo não entra em receita nova | `ingredienteInativoNaoEntraEmReceitaNova`, no mesmo arquivo |
| Receita sem ingrediente é recusada | `receitaSemIngredienteERecusada`, no mesmo arquivo |
| Receita oculta não existe para os outros | `receitaOcultaNaoExisteParaOutrosUsuarios`, no mesmo arquivo |
| Arquivo que não é imagem é recusado | `arquivoQueNaoEImagemERecusado`, em [FotoReceitaServiceTest](src/test/java/volvet/meu_cardapio/receita/FotoReceitaServiceTest.java) |
| A senha é guardada somente como hash | `senhaEGuardadaSomenteComoHash`, em [UsuarioServiceTest](src/test/java/volvet/meu_cardapio/usuario/UsuarioServiceTest.java) |

### Como Estudar uma Regra no Código

1. Escreva a regra em uma frase, sem termos técnicos.
2. Encontre a classe `Service` responsável. É nela que fica a maior parte das regras, e não na tela.
3. Procure por `RegraDeNegocioException`: cada uma marca algo que o sistema não permite, com a mensagem mostrada ao usuário.
4. Leia o teste da regra. Veja o que ele prepara, o que ele faz e o que ele confere.
5. Mude a regra na sua cópia, rode os testes e veja o que quebra. Depois, explique por que quebrou.

## Exercícios Propostos

O que ainda não existe no projeto é um bom ponto de partida para praticar. Em cada exercício, comece escrevendo as regras
em frases, depois os testes e só então o código.

| Nível | Exercício | Regras para decidir antes de programar |
| --- | --- | --- |
| Iniciante | Trocar a própria senha | A senha atual precisa ser informada? O que muda se a nova for igual à antiga? |
| Iniciante | Conversor de porções | Como arredondar as quantidades? O que fazer com "a gosto"? A receita gravada pode mudar? |
| Intermediário | Administração de usuários | Quem pode desativar uma conta? O administrador pode desativar a si mesmo? E o último administrador? |
| Intermediário | Curtidas | Uma pessoa pode curtir a mesma receita duas vezes? Pode curtir a própria receita? |
| Intermediário | Busca sem acentos | "pao" deve encontrar "pão"? Onde resolver: no banco ou na aplicação? |
| Avançado | Busca por ingredientes disponíveis | A receita precisa ter todos os ingredientes informados ou basta um? Como mostrar o que falta? |
| Avançado | Comentários | Quem pode apagar um comentário? O que acontece com eles quando a receita é excluída? |
| Avançado | Recuperação de senha por e-mail | Por quanto tempo o link vale? Quantas vezes pode ser usado? O que responder para um e-mail sem conta? |

## Limitações Conhecidas

- Não há curtidas, comentários, favoritos nem avaliações.
- Não há busca por ingredientes disponíveis nem conversor de porções.
- A recuperação de senha tem apenas a tela; nenhum e-mail é enviado.
- O usuário não consegue alterar o próprio nome nem a senha.
- Não há tela para o administrador desativar contas.
- Não há bloqueio depois de várias tentativas de login com senha errada.
- A tela de cadastro avisa quando um e-mail já está em uso, o que permite descobrir se um e-mail tem conta.
- A busca por texto diferencia acentos.
- Fotos tiradas com o celular deitado podem aparecer giradas, porque a orientação gravada pela câmera não é lida.
- As fotos ficam no banco de dados, o que aumenta o tamanho dos backups.
- Não há páginas de termos de uso nem de política de privacidade.

## Tecnologias

| Tecnologia | Papel no projeto |
| --- | --- |
| Java 25 | Linguagem |
| Spring Boot 4.2 | Base da aplicação |
| Spring MVC e Thymeleaf | Telas montadas no servidor |
| Spring Security | Login, perfis e proteção das rotas |
| Spring Data JPA e Hibernate | Acesso ao banco de dados |
| PostgreSQL | Banco de dados |
| Flyway | Criação e evolução das tabelas |
| MapStruct e Lombok | Menos código repetitivo |
| JUnit 5, Mockito e AssertJ | Testes |

A interface usa CSS próprio, em um único arquivo, e as telas atuais não usam JavaScript. Não há Node, etapa de build de
front-end nem Docker: para rodar, bastam o Java e o PostgreSQL.

## Dados Fictícios e Privacidade

Todos os nomes, e-mails e receitas dos dados de demonstração são fictícios. Qualquer semelhança com pessoas reais é
coincidência.

Se você instalar o Meu Cardápio e cadastrar pessoas reais, será responsável pelo tratamento desses dados, conforme a LGPD
(Lei nº 13.709/2018). Antes de abrir uma instância ao público, escreva os seus termos de uso e a sua política de
privacidade.

## Licença

O Meu Cardápio é distribuído sob a [PolyForm Noncommercial License 1.0.0](LICENSE). Em resumo:

| Pode | Não pode |
| --- | --- |
| Estudar, usar e modificar o código para fins não comerciais | Vender o Meu Cardápio ou usá-lo com finalidade comercial |
| Usar em instituições de ensino, em projetos pessoais, em organizações beneficentes e em órgãos públicos | Repassar o código sem os termos da licença e o aviso de direitos autorais abaixo |
| Distribuir cópias, modificadas ou não, para fins não comerciais | |

O software é fornecido como está, sem garantias. Este resumo só ajuda na leitura: o que vale é o texto do arquivo
[LICENSE](LICENSE), em inglês.

Hélton Nunes é o titular dos direitos autorais do Meu Cardápio. O projeto não está à venda, e qualquer uso comercial
depende de autorização do autor, pelo GitHub: [heltonrn](https://github.com/heltonrn).

Required Notice: Copyright 2026 Hélton Nunes (https://github.com/heltonrn/meu_cardapio)

As bibliotecas usadas pelo projeto mantêm as próprias licenças.

## Documentação Técnica

### Pré-requisitos

- JDK 25
- PostgreSQL instalado na sua máquina, na porta 5432
- Maven: use o wrapper que acompanha o projeto (`mvnw` no Linux e no macOS, `mvnw.cmd` no Windows)

### Primeira Vez

1. Crie os dois bancos, uma vez só. No `psql` ou no pgAdmin:

   ```sql
   CREATE DATABASE meu_cardapio;
   CREATE DATABASE meu_cardapio_teste;
   ```

   O primeiro é o da aplicação. O segundo é usado somente pelos testes. As tabelas são criadas pelo Flyway quando a
   aplicação sobe.

2. Copie `application-local.properties.exemplo` para `application-local.properties`, na mesma pasta, e informe:

   - o usuário e a senha do seu PostgreSQL;
   - o nome, o e-mail e a senha do primeiro administrador.

   Esse arquivo está no `.gitignore`: fica só na sua máquina e não vai para o Git.

### Rodar

```
mvnw spring-boot:run
```

Depois, abra http://localhost:8080.

- **Primeiro administrador:** é criado quando a aplicação sobe, com os dados do `application-local.properties`, e somente
  se ainda não existir nenhum administrador. Não existe senha de administrador fixa no código.
- **Usuários comuns:** criam a própria conta na tela de cadastro.
- **Dados de demonstração (opcional):** no `application-local.properties`, tire o `#` da linha
  `meu-cardapio.demonstracao.senha` e escolha uma senha de 8 a 72 caracteres. Ao subir, a aplicação cria quatro usuários
  fictícios com receitas: `mariana@exemplo.com`, `rafael@exemplo.com`, `joana@exemplo.com` e `lucas@exemplo.com`, todos
  com a senha que você escolheu. Não use esses dados em uma instância pública.

### Testes

```
mvnw test
```

Os testes que usam banco rodam no `meu_cardapio_teste`, e cada um desfaz o que gravou ao terminar.

| Tipo | Como reconhecer | O que confere |
| --- | --- | --- |
| Unidade | `...ServiceTest` | As regras de negócio, sem banco e sem servidor web |
| Web | `...WebTest` | Rotas, segurança e o que as telas mostram, com os serviços simulados |
| Integração | `...IntegracaoTest` | Consultas, migrações e restrições, no PostgreSQL de verdade |

### Configuração

O `application.properties` vai para o Git e traz apenas valores padrão. O que é particular entra pelo
`application-local.properties` ou por variáveis de ambiente:

| Variável de ambiente | Para que serve |
| --- | --- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Banco de dados da aplicação |
| `DB_TEST_URL` | Banco de dados dos testes |
| `ADMIN_NOME`, `ADMIN_EMAIL`, `ADMIN_SENHA` | Primeiro administrador |
| `DEMO_SENHA` | Liga os dados de demonstração |
| `FOTO_TAMANHO_MAXIMO_MB` | Tamanho máximo da foto (o padrão é 5) |

**Nunca** coloque senha real no `application.properties`.

### Estrutura

O código é organizado por assunto, e não por camada: tudo o que diz respeito a receitas fica no pacote `receita`.

```
volvet.meu_cardapio
├── seguranca       login, rotas protegidas, usuário logado e criação do primeiro administrador
├── usuario         conta, cadastro público e perfis
├── categoria       cadastro de categorias
├── caracteristica  cadastro de características alimentares
├── ocasiao         cadastro de ocasiões
├── ingrediente     cadastro de ingredientes
├── unidade         cadastro de unidades de medida
├── receita         receitas, ingredientes da receita, foto, busca com filtros e moderação
├── feed            telas do feed, do Explorar e da página do autor
├── administracao   entrada da área administrativa
├── demonstracao    dados fictícios opcionais
├── compartilhado   paginação, exceções e utilidades usadas por mais de um pacote
└── config          relógio da aplicação
```

Dentro de cada pacote, os nomes das classes dizem o papel de cada uma:

| Sufixo | Papel |
| --- | --- |
| `Controller` | Recebe a requisição, chama o serviço e escolhe a tela |
| `Service` | Aplica as regras de negócio |
| `Repository` | Consulta e grava no banco |
| `Formulario` | Dados que chegam de uma tela, com as validações |
| `Mapper` | Converte entre formulário e entidade |

As telas ficam em `src/main/resources/templates`, o CSS em `src/main/resources/static/css` e as migrações em
`src/main/resources/db/migration` (`V{n}__descricao.sql`). Migração já aplicada não é editada: cada mudança no banco é uma
migração nova.
