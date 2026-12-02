// O navegador usa a aplicação disponível em AF_BASE_URL; não inicia serviços.
const {chromium}=require(process.env.PLAYWRIGHT_MODULE || 'playwright');
const assert=require('node:assert/strict');
(async()=>{
 const browser=await chromium.launch({headless:true,args:['--no-sandbox','--disable-dev-shm-usage','--disable-gpu']});
 const page=await browser.newPage({viewport:{width:1280,height:800}});const errors=[];
 page.on('pageerror',e=>errors.push(e.message));
 const base=process.env.AF_BASE_URL||'http://127.0.0.1:3000';
 try{
  await page.goto(base);await page.locator('#password').fill('aluno-af-2026');await page.locator('#login-form button').click();await page.locator('#workspace').waitFor();
  assert.equal(await page.locator('#training-nav').isVisible(),false);
  await page.locator('#assessment-form button').click();await page.locator('#assessment-result .level').waitFor();
  await page.locator('[data-view=recommendation]').click();await page.locator('#recommendation-form textarea').fill('Java APIs REST');await page.locator('#recommendation-form button').click();await page.locator('#recommendation-result .source').first().waitFor();assert.match(await page.locator('#recommendation-result').innerText(),/Java/);
  await page.locator('[data-view=plans]').click();const objective='Java APIs REST '+Date.now();await page.locator('#plan-form textarea').fill(objective);await page.locator('#plan-form button').click();await page.locator('.plan').filter({hasText:objective}).waitFor();
  const plan=page.locator('.plan').filter({hasText:objective});await plan.locator('[data-authorize]').click();await page.getByText('Marque a autorização explícita').waitFor();await plan.locator('.authorize-check').check();await plan.locator('[data-authorize]').click();await page.getByText('AUTORIZADO',{exact:true}).first().waitFor();await plan.locator('[data-complete]').first().click();await page.getByText('Plano atualizado. A ação foi registrada no histórico.').waitFor();
  await page.locator('[data-view=catalog]').click();await page.getByText('Fundamentos de programação',{exact:true}).first().waitFor();
  await page.setViewportSize({width:390,height:844});assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth));
  if(process.env.AF_SCREENSHOT)await page.screenshot({path:process.env.AF_SCREENSHOT,fullPage:true});
  await page.locator('#logout').click();await page.locator('#username').fill('gestor');await page.locator('#password').fill('gestor-af-2026');await page.locator('#login-form button').click();await page.locator('#workspace').waitFor();
  await page.locator('[data-view=catalog]').click();await page.locator('#course-form [name=title]').fill('Curso E2E');await page.locator('#course-form [name=description]').fill('Curso criado no teste de navegador.');await page.locator('#course-form button').click();await page.getByText('Curso cadastrado no catálogo.').waitFor();
  await page.locator('#collaborator-form [name=nome]').fill('Pessoa Teste');await page.locator('#collaborator-form button').click();await page.getByText('Colaborador cadastrado.').waitFor();
  await page.locator('[data-view=training]').click();await page.locator('#training-form button').click();await page.locator('.training-job').first().waitFor();assert.match(await page.locator('.training-job .status').first().innerText(),/PENDENTE_PUBLICACAO|FILA|EXECUTANDO|CONCLUIDO|FALHOU/);
  assert.deepEqual(errors,[]);console.log('PASS: login, ML real, fontes, consentimento, plano, catálogo, cadastro, solicitação pendente e viewport móvel.');
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
