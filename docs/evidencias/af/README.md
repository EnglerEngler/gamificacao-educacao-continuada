# Evidências da AF

A pasta da AF é separada das [evidências históricas de B1](../b1/). As verificações abaixo foram executadas no WSL em 01/12/2026 com recursos limitados:

- `mvn test`: 32 testes Java passaram, incluindo sete de integração da AF com H2, inteligência simulada e RabbitMQ indisponível, e dois testes do Spring AI com provedor simulado. Esses testes não demonstram o funcionamento do broker real.
- `mvn -Dtest=SpringAiAdapterTest test`: dois testes adicionais passaram com provedor OpenAI simulado; um percorre geração de resposta e outro a chamada de ferramenta de leitura do agente. Não houve chamada a modelo externo.
- `pytest -q af/ml/tests`: três testes passaram. Eles exercitam o modelo com dados sintéticos, a busca de documentos, autorização por token e o worker com callback e fila simulados.
- Groq real (01/12/2026): Core Spring AI e FastAPI locais produziram respostas para recomendação (`SPRING_AI_RAG`) e plano (`SPRING_AI_AGENT`) com o modelo `openai/gpt-oss-20b`; chave armazenada apenas em `.env` local ignorado pelo Git. A execução utilizou dados de teste, não comprova desempenho sob carga.
- `node --check af/frontend/app.js`: sintaxe JavaScript aprovada.
- `af/tests/e2e.cjs`: Playwright passou nos fluxos de login, classificação, fontes, autorização e conclusão de plano, catálogo, cadastro e solicitação pendente, inclusive viewport de 390 pixels. [Captura móvel](interface-mobile.png). A execução usou Core, gateway e FastAPI reais, H2 em memória e um proxy HTTP local simples para servir o frontend; RabbitMQ estava indisponível e não havia chave de LLM. Foi verificado HTTP 404 para o callback interno acessado pelo gateway.

As evidências acima são testes locais de componentes; a execução completa e a carga são descritas abaixo.

## Execução Docker e carga — 02/12/2026

- `docker compose up --build` construiu e iniciou frontend, gateway, Core, PostgreSQL, RabbitMQ, FastAPI e worker. Na primeira tentativa, o RabbitMQ falhou por permissões da cookie; o healthcheck foi corrigido e a inicialização foi repetida com volume novo. O nome do nó RabbitMQ foi fixado para preservar sua identidade após recriação.
- Playwright repetido sobre Nginx, gateway, Core, PostgreSQL e FastAPI em contêineres: login, classificação, fontes/Groq, autorização e conclusão de plano, cadastros, requisição de treinamento e tela móvel passaram. [Captura](interface-mobile-docker.png).
- [Treinamento real](treinamento-real.txt): mensagem chegou ao RabbitMQ e worker; resultado foi persistido e exibido com estados. [Recuperação](recuperacao-real.txt): solicitação aceita enquanto ML, worker e RabbitMQ estavam parados e concluída após retorno. Os dados de treino são sintéticos.
- Medição com [gerador HTTP assíncrono](../../../af/tests/carga-http.py), abrindo 300 conexões simultâneas e incluindo estabelecimento de conexão: quatro execuções, 300 respostas HTTP 200 em cada, p95 de 1,3147 s, 1,3012 s, 1,1079 s e 1,2599 s. Docker Desktop reportou 8 CPUs e 3,68 GiB; Core e gateway configurados com quatro processadores ativos. Todas as chamadas usaram os mesmos quatro indicadores e a mesma conta `aluno`, com autenticação em cache já aquecida: são 300 conexões concorrentes, não 300 contas distintas. É uma medição localizada, não garantia para dados, contas ou ambientes diferentes.
- Outro gerador, usando `httpx` e seu pool de 300 conexões, mediu [p95 de 3,8952 s](carga-httpx.json), com 300 sucessos. A diferença entre geradores indica que o ambiente e o cliente influenciam o resultado; não é possível afirmar que RNF01 esteja demonstrado para todos os cenários de 300 usuários.

As alterações ainda exigem o fluxo real de participação e aprovação da equipe e o vídeo não listado. A geração com Groq depende de chave externa válida e não é distribuída no repositório.
