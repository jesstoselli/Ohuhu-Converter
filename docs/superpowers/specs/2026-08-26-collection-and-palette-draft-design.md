# Minha Coleção e paleta em progresso

## Objetivo

Permitir que a pessoa registre os marcadores que possui e monte manualmente uma paleta enquanto navega pelo catálogo. Coleção, paleta em progresso e paletas favoritas são estados distintos e permanecem totalmente offline em Android e iOS.

## Navegação

A barra inferior terá quatro destinos: **Converter**, **Sets**, **Palette** e **Collection**. **Favorites** deixa de ser um destino raiz e passa a ser uma seção interna de Palette, alternável entre **Create** e **Favorites**.

A tela de detalhes de um marcador terá duas ações independentes:

- marcar ou desmarcar o marcador em Minha Coleção;
- adicionar o marcador à paleta em progresso.

Depois de adicionar uma cor, a tela permanece nos detalhes e mostra uma confirmação com a ação **View palette**.

## Minha Coleção

A coleção será persistida como um conjunto de IDs dos marcadores Ohuhu atuais. A participação de sets será derivada desses IDs, sem armazenar estado duplicado.

Cada set terá três estados:

- vazio: nenhum marcador do set pertence à coleção;
- parcial: apenas parte dos marcadores pertence à coleção;
- completo: todos pertencem à coleção.

Selecionar um set vazio ou parcial adiciona todos os seus marcadores; selecionar um set completo remove todos. Depois disso, marcadores individuais continuam editáveis.

A tela Collection mostrará os marcadores possuídos e oferecerá estas ordenações:

- código novo crescente;
- código novo decrescente;
- grupo de cor.

Os códigos usarão ordenação alfanumérica natural. Os grupos serão **Neutral**, **Red/Pink**, **Orange/Yellow**, **Green**, **Blue/Cyan** e **Purple**. A classificação reutilizará os limites atuais dos estilos da Palette: cromaticidade OKLab abaixo de `0.025` será Neutral; as demais cores serão divididas pelos intervalos de matiz `330°–25°`, `25°–100°`, `100°–190°`, `190°–260°` e `260°–330°`, respectivamente. Dentro de cada grupo, as cores serão ordenadas de forma estável por matiz, luminosidade e código.

Sets e Palette terão um filtro opcional para exibir ou gerar apenas com marcadores de Minha Coleção. Uma coleção vazia ou um filtro sem candidatos produzirá uma mensagem explicativa, sem alterar o estado atual.

## Workspace único de Palette

A paleta exibida em **Create** também será a paleta em progresso. Não haverá um segundo construtor manual.

Adicionar uma cor pelos detalhes:

- insere a cor no fim da paleta;
- marca a posição como travada;
- aumenta o tamanho-alvo quando necessário;
- rejeita duplicatas;
- rejeita a nona cor.

O draft aceita de uma a oito cores. O tamanho-alvo não pode ser reduzido abaixo da quantidade de posições travadas. O botão **Generate** preserva as posições travadas e completa apenas os espaços livres, respeitando tamanho, set, estilo e o filtro de coleção.

Alterar um filtro remove somente as cores geradas e preserva as posições travadas. **Clear** remove todas as cores e travas. Salvar exige de três a oito cores, cria uma paleta favorita usando o fluxo existente e não limpa o draft.

O draft será persistido com IDs de marcadores, ordem, travas, tamanho-alvo e filtros. Ao carregar, IDs ausentes do catálogo serão ignorados com segurança.

## Arquitetura

Três domínios permanecem separados:

- `Collection`: armazenamento, repositório e state holder para IDs possuídos;
- `PaletteDraft`: armazenamento e state holder do workspace atual;
- `Favorites`: fluxo existente de paletas finalizadas.

As abstrações de armazenamento ficam em `commonMain`, com implementações locais em Android e iOS seguindo o padrão já usado por favoritos. `ReadyApp` cria os holders e conecta as ações entre detalhes, Sets, Palette e Collection.

A conversão RGB/OKLab e a classificação por grupo serão extraídas para uma unidade compartilhada, usada por Collection e pelos estilos de Palette, evitando regras duplicadas.

## Mensagens e limites

Mensagens curtas cobrirão:

- cor já presente na paleta;
- limite de oito cores;
- mínimo de três cores para salvar;
- coleção vazia;
- nenhum candidato para os filtros;
- falha de leitura ou gravação local.

Uma falha de persistência não deve apagar o estado em memória durante a sessão.

## Testes e validação

Testes comuns cobrirão:

- persistência e restauração da coleção e do draft;
- seleção vazia, parcial e completa de sets;
- adição, duplicatas, limite de oito e mínimo para salvar;
- geração preservando posições travadas;
- mudança de filtros preservando cores manuais;
- filtros por coleção;
- ordenação natural e classificação por grupo de cor;
- descarte seguro de IDs inexistentes.

A validação final executará os testes do módulo compartilhado para Android e iOS e um build Android. A navegação e os estados visuais serão conferidos manualmente nos fluxos principais.
