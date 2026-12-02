# Evidências da AF

A pasta da AF é separada das [evidências históricas de B1](../b1/). As verificações abaixo foram executadas no WSL em 01/12/2026 com recursos limitados:

- `mvn test`: 30 testes Java passaram, incluindo sete de integração da AF com H2, inteligência simulada e RabbitMQ indisponível. Esses testes não demonstram o funcionamento do broker real.
- `mvn -Dtest=SpringAiAdapterTest test`: dois testes adicionais passaram com provedor OpenAI simulado; um percorre geração de resposta e outro a chamada de ferramenta de leitura do agente. Não houve chamada a modelo externo.
- `pytest -q af/ml/tests`: três testes passaram. Eles exercitam o modelo com dados sintéticos, a busca de documentos, autorização por token e o worker com callback e fila simulados.
- Groq real (01/12/2026): Core Spring AI e FastAPI locais produziram respostas para recomendação (`SPRING_AI_RAG`) e plano (`SPRING_AI_AGENT`) com o modelo `openai/gpt-oss-20b`; chave armazenada apenas em `.env` local ignorado pelo Git. A execução utilizou dados de teste, não comprova desempenho sob carga.
- `node --check af/frontend/app.js`: sintaxe JavaScript aprovada.
- `af/tests/e2e.cjs`: Playwright passou nos fluxos de login, classificação, fontes, autorização e conclusão de plano, catálogo, cadastro e solicitação pendente, inclusive viewport de 390 pixels. [Captura móvel](interface-mobile.png). A execução usou Core, gateway e FastAPI reais, H2 em memória e um proxy HTTP local simples para servir o frontend; RabbitMQ estava indisponível e não havia chave de LLM. Foi verificado HTTP 404 para o callback interno acessado pelo gateway.

A execução integral do Compose, broker real e teste de carga RNF01 dependem de verificações adicionais; não considere estes itens concluídos apenas com os testes acima.
