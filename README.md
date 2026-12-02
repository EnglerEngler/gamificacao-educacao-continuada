# Aprende+ — Avaliação Final de Arquitetura

Plataforma de educação continuada que preserva o cadastro da aplicação anterior e acrescenta classificação de competências, recomendações fundamentadas em documentos, planos de orientação autorizados e acompanhamento de treinamentos de modelos.

**Equipe:** Eduardo Bismara Nastri (RA 211466), Khevyn Henrique Guedes T. Alves (RA 223761), João Victor Cardoso Engler Rizzi de Araujo (RA 236602).

**Documentação e entrega da AF:** [requisitos, decisões e roteiro](docs/af/README.md).

**Atividade B1 anterior:** [registro arquitetural](docs/arquitetura/README.md), [desafios](labs/README.md) e [evidências](docs/evidencias/b1/README.md).

## Executar a aplicação

Com Docker Desktop ou Docker Engine com Compose disponível, na raiz do repositório:

```bash
docker compose up --build
```

Acesse http://localhost:3000. O primeiro build e a inicialização podem demorar; aguarde os serviços ficarem disponíveis. Para encerrar, use Ctrl+C. Os dados são mantidos nos volumes Docker. O gateway fica em http://localhost:8080; o painel RabbitMQ, em http://localhost:15672.

| Perfil de demonstração local | Usuário | Senha padrão |
| --- | --- | --- |
| Colaborador | `aluno` | `aluno-af-2026` |
| Outro colaborador | `outra` | `outra-af-2026` |
| Gestor | `gestor` | `gestor-af-2026` |

São credenciais e dados de demonstração, não uma configuração de produção. O cache de autenticações válidas dura até dois minutos; em um sistema real são necessárias gestão de contas, revogação e TLS. Copie `.env.example` para `.env` para mudar as senhas e configurar `OPENAI_API_KEY` antes de subir os serviços. Sem chave, a busca de documentos funciona e a interface informa que a geração por LLM está indisponível. Para acessar um provedor real são necessários chave válida, rede e eventual saldo. Não insira dados pessoais no objetivo de aprendizagem.

Para a Groq, coloque a chave no `.env` como `OPENAI_API_KEY`, use `OPENAI_BASE_URL=https://api.groq.com/openai` e `OPENAI_MODEL=openai/gpt-oss-20b`. O Spring AI acrescenta `/v1/chat/completions` a esse endereço. A configuração é compatível com a [API da Groq](https://console.groq.com/docs/openai); o arquivo `.env` é privado e não deve ser enviado ao Git.

## C4 — Contexto (nível 1)

```mermaid
flowchart LR
  C[Colaborador] --> A[Aprende+]
  G[Gestor] --> A
  A --> L[Provedor de LLM opcional]
```

O colaborador consulta cursos, avalia competências e controla seu plano. O gestor cadastra colaboradores e cursos e acompanha treinamento. O provedor externo só é chamado quando configurado; os documentos incluídos são exemplos para a avaliação.

## C4 — Contêineres (nível 2)

```mermaid
flowchart LR
 U[Usuário no navegador] -->|HTTP| F[Frontend HTML/JS · Nginx]
 subgraph plataforma["Aprende+ · implantação local com Docker Compose"]
 F -->|REST síncrono| G[Spring Cloud Gateway]
 G -->|REST síncrono| C[Core · Spring Boot / Spring AI]
 C -->|JDBC| P[(PostgreSQL)]
 C -->|REST síncrono| M[FastAPI · classificação e recuperação]
 C -->|mensagem persistente| R[(RabbitMQ)]
 R -->|fila assíncrona| W[Worker Python · treinamento]
 W -->|atualização REST interna| C
 W --> V[(Volume de modelos)]
 M --> V
 end
 C -->|Spring AI · geração RAG e orientação do agente| L[Provedor de LLM externo]
```

Gateway concentra a entrada HTTP e bloqueia o callback interno. Core mantém os registros e a política de consentimento. FastAPI classifica e recupera fontes; o worker treina sem bloquear a API. REST é usado para consultas cujo resultado é necessário na resposta; RabbitMQ desacopla um processamento demorado, com solicitação persistida antes da publicação e confirmação do consumidor. A disponibilidade e o tempo dependem da infraestrutura efetivamente utilizada.

## C4 — Componentes do Core (nível 3)

```mermaid
flowchart LR
 API[Adaptador HTTP e segurança] --> S[Casos de uso de aprendizagem]
 API --> T[Solicitação e acompanhamento de treino]
 S --> D[Domínio: competência e política do plano]
 S --> IP[Porta de inteligência]
 S --> RP[Porta de registros]
 IP --> IA[Adaptador FastAPI / Spring AI]
 RP --> DB[Adaptador JDBC]
 T --> RP
 T --> MQ[Adaptador RabbitMQ]
```

As regras de domínio e as portas não dependem de HTTP, JDBC ou de um provedor de IA. Os adaptadores implementam as integrações; o módulo de treinamento usa infraestrutura RabbitMQ diretamente, uma limitação da separação atual. A solução é híbrida: Core modular e serviços separados de IA/gateway/worker, não uma decomposição completa do domínio em microsserviços.

## C4 — Código (nível 4)

O fluxo de autorização mostra onde o Core decide se o usuário pode acompanhar um curso e onde persiste a decisão.

```mermaid
classDiagram
  AfController --> LearningService : authorize e complete
  LearningService --> PlanPolicy : verifica consentimento e estado
  LearningService --> RecordPort : bloqueia e atualiza o plano
  RecordPort <|.. JdbcRecordAdapter : implementa
  class RecordPort {
    <<interface>>
  }
```

## Implantação

O Compose cria contêineres `frontend`, `gateway`, `core`, `ml`, `ml-worker`, `postgres` e `rabbitmq` em rede privada; somente frontend, gateway e painel RabbitMQ são publicados em `127.0.0.1`. Os volumes persistem banco, mensagens e modelos. Não há configuração de alta disponibilidade, TLS ou autoscaling; a instalação é local e demonstrativa. O catálogo de cursos criado pelo gestor não é automaticamente incorporado às fontes estáticas do RAG.

## Estrutura e avaliação

- [Requisitos, atribuição planejada, ASRs, ADRs, riscos e roteiro do vídeo](docs/af/README.md).
- [Fontes oficiais da AF](docs/af/fontes/) e [evidências da AF](docs/evidencias/af/).
- `src/`: Core Spring Boot; `af/gateway/`: gateway; `af/ml/`: FastAPI e worker; `af/frontend/`: interface.
- A recomendação usa recuperação lexical TF-IDF nas fontes fornecidas, não embeddings vetoriais; o classificador usa dados sintéticos. As métricas e limites devem ser apresentados como tais.
- RNF01 exige p95 até 2 segundos com 300 usuários simultâneos. Uma medição com 300 conexões usando a mesma conta ficou abaixo da meta, mas outro gerador excedeu 2 segundos; veja os [resultados e limitações](docs/evidencias/af/README.md) e meça no ambiente de apresentação.
