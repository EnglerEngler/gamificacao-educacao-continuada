# AF — requisitos e documentação de apoio

O [README principal](../../README.md) contém a arquitetura C4, execução e equipe. O [enunciado da AF](fontes/AF_Facens_v3.pdf) é a referência para a aplicação; os arquivos nesta pasta preservam as fontes recebidas. Os materiais de B1 permanecem separados em `docs/arquitetura`, `docs/adr`, `labs` e `docs/evidencias/b1`.

## Requisitos e divisão planejada

As seis entregas abaixo decompõem os requisitos do enunciado em duas funcionalidades por integrante. A tabela é um plano de apresentação e responsabilidade, não uma declaração de autoria ou de commits já feitos. A equipe deve confirmar e executar as contribuições e revisões reais no GitHub.

| Integrante | Funcionalidade nova 1 | Funcionalidade nova 2 | Onde apresentar |
| --- | --- | --- | --- |
| Eduardo Bismara Nastri · RA 211466 | RF02: classificação de competências por ML | RF05: recebimento durável da solicitação de treinamento | `af/ml/model.py`, `af/ml/app.py`, `TrainingService.java`, tela Competências |
| Khevyn Henrique Guedes T. Alves · RA 223761 | RF03: recuperação de documentos e recomendação com Spring AI | RF05: acompanhamento de estados e métricas do treinamento | `af/ml/app.py`, `IntelligenceAdapter.java`, `af/ml/worker.py`, tela Treinamentos |
| João Victor Cardoso Engler Rizzi de Araujo · RA 236602 | RF04: proposta de plano de orientação baseada em fontes | RF04: consentimento, ações restritas, revogação e histórico | `LearningService.java`, `PlanPolicy.java`, tela Meu plano |

Na B1, a API já recomendava cursos e recuperava trechos para responder a perguntas. A extensão de Khevyn combina a busca por objetivo em documentos de cursos com geração em Spring AI, identifica as fontes e salva a recomendação no histórico individual. No vídeo, mostrem esse fluxo e o acompanhamento de um treinamento até as métricas finais. [API anterior](../../services/ia/main.py) · [Casos de uso da AF](../../src/main/java/br/edu/unifacens/gamificacao/af/application/LearningService.java).

RF01 é atendido pelo cadastro e consulta de colaboradores e cursos, preservando e estendendo o sistema anterior. RF04 exige autorização: o plano é proposto antes do consentimento, mas as atividades só podem ser registradas depois de autorizadas. Cada operação verifica o proprietário; o agente consulta apenas as fontes disponibilizadas como ferramenta de leitura. O usuário pode revogar e consultar o histórico. O modelo é ilustrativo e seu treinamento utiliza dados sintéticos, sem garantia de validade para decisões profissionais.

## ASRs e decisões

### ASR 1 — desempenho da classificação (RNF01)

**Cenário:** até 300 usuários simultâneos solicitam classificação; 95% das respostas devem ocorrer em até 2 segundos. **Decisão:** inferência síncrona em serviço FastAPI separado, modelo carregado em memória e tráfego HTTP via gateway e Core. **Alternativas:** treinar em cada requisição seria mais simples conceitualmente, mas aumentaria latência; processamento assíncrono impediria resposta imediata. **Consequências:** serviço pode escalar separadamente, mas há custo de rede, e a meta deve ser demonstrada com carga e recursos definidos; nenhuma garantia é presumida.

### ASR 2 — treinamento com serviço de ML indisponível (RNF02)

**Cenário:** gestor solicita treinamento enquanto o ML ou broker está indisponível. **Decisão:** gravar a solicitação no banco antes de tentar publicar, usar mensagens persistentes confirmadas e repetir publicações pendentes; worker confirma a mensagem após registrar resultado e callback. **Alternativas:** chamada HTTP direta falharia junto com o ML; fila sem persistência anterior perderia solicitações em falha de publicação. **Consequências:** aceitação e execução são separadas; dependem do banco disponível, retorno do broker e worker. Há maior complexidade de idempotência e operação.

### ASR 3 — privacidade e controle de ferramentas (RNF03)

**Cenário:** um colaborador pede orientação e um agente pode consultar cursos ou registrar acompanhamento. **Decisão:** autenticação por perfil, registros por proprietário, dados mínimos enviados à classificação, ferramenta de consulta somente leitura, ações de acompanhamento limitadas ao plano autorizado e auditoria/revogação. **Alternativas:** permitir que um LLM execute comandos arbitrários simplificaria a demonstração, mas ampliaria acesso e risco. **Consequências:** as decisões de escrita são verificadas no Core, não pelo modelo; autenticação de demonstração e HTTP local exigem substituição para produção.

### ADR transversal — arquitetura híbrida e comunicação

**Contexto:** é necessário evoluir a aplicação existente, separar a inteligência e permitir treinamento sem bloqueio, com uma equipe pequena. **Decisão:** manter domínio de negócio modular em Spring Boot e separar gateway, FastAPI e worker. Usar REST para consulta/classificação e RabbitMQ para treinamento. **Justificativa:** melhor coesão e possibilidade de evolução independente da IA (RNF04), sem dividir cada capacidade em serviço próprio. **Trade-offs:** mais contêineres e observabilidade/operação do que monólito; menos isolamento do que microsserviços completos. A infraestrutura e o provedor de IA geram custo operacional (RNF05), por isso o Compose é uma demonstração de baixo porte, não dimensionamento de produção.

## Roteiro de apresentação — 20 minutos

O envio exige **um vídeo do YouTube como não listado**, com os três integrantes de câmera aberta durante toda a gravação. Cada um deve mostrar sua parte da documentação e do código realmente desenvolvido. A ordem abaixo segue o enunciado Canvas. Ajustem os tempos sem ultrapassar o limite combinado.

| Tempo | Ordem obrigatória | Conteúdo sugerido |
| --- | --- | --- |
| 0:00–1:30 | a. Equipe | Nome completo, RA, projeto Aprende+ e data da gravação. |
| 1:30–3:30 | b. Problema e requisitos | Objetivo, RF01–RF05 e divisão de duas funcionalidades por integrante. |
| 3:30–6:00 | c. C4 no README | Percorrer contexto, contêineres, componentes e implantação. |
| 6:00–10:00 | d. Serviços e módulos | Cada integrante mostra suas duas funcionalidades, o código correspondente e funcionamento. |
| 10:00–12:00 | e. Microsserviços e gateway | Gateway, limites dos serviços, Core modular e razões da solução híbrida. |
| 12:00–13:30 | f. Hexagonal / clean | Domínio, portas, adaptadores e limitação do módulo de treinamento. |
| 13:30–16:00 | g. Comunicações | REST síncrono e fila assíncrona, persistência, retry e compensações. |
| 16:00–18:30 | h. Limitações | Dados sintéticos, fontes ilustrativas, autenticação local, geração sem chave e resultados reais dos testes de carga. |
| 18:30–20:00 | i. Considerações finais | Retomar decisões, demonstrar o comando único e encerrar. |

## Entregas externas que precisam da equipe

1. Cada integrante deve desenvolver suas duas partes, fazer seus próprios commits em branch e abrir pull request; o tech lead deve revisar e aprovar a integração à `main`, conforme instrução da avaliação. Não atribua commits ou aprovação a pessoas que não os fizeram.
2. Gravar a apresentação com todos de câmera aberta, publicar no YouTube como **não listado**, conferir o link e enviar no Canvas. O link do repositório também deve ser enviado conforme solicitado.
3. Configurar uma chave válida caso a apresentação demonstre geração por LLM real. Repetir o Compose e os testes no computador da apresentação; conferir portas e recursos e apresentar as limitações das medições da RNF01 registradas nas evidências.
