package br.edu.unifacens.gamificacao.af;
import br.edu.unifacens.gamificacao.af.application.IntelligencePort;
import br.edu.unifacens.gamificacao.af.domain.Competence;
import br.edu.unifacens.gamificacao.af.domain.PlanPolicy;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(properties={"spring.profiles.active=af,h2","af.publish-interval=3600000"}) @AutoConfigureMockMvc
class AfIntegrationTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper json;
 @MockBean IntelligencePort ai;
 @Test void validacaoDeIndicadores(){assertThrows(IllegalArgumentException.class,()->new Competence(-1,2,8,6));assertThrows(IllegalArgumentException.class,()->new Competence(1,2,Double.NaN,6));assertThrows(IllegalArgumentException.class,()->new Competence(1,2,11,6));assertDoesNotThrow(()->new Competence(12,4,8,6));}
 @Test void fronteirasDeAutorizacao()throws Exception{
  mvc.perform(get("/api/af/me")).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/af/me").with(httpBasic("aluno","aluno-af-2026"))).andExpect(status().isOk());
  mvc.perform(get("/api/af/me").with(httpBasic("aluno","senha-errada"))).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/af/training").with(httpBasic("aluno","aluno-af-2026"))).andExpect(status().isForbidden());
  mvc.perform(post("/api/af/internal/training/"+UUID.randomUUID()).contentType("application/json").content("{\"status\":\"EXECUTANDO\"}")).andExpect(status().isUnauthorized());
 }
 @Test void treinamentoAceitoSemMlERabbitEReenvioIdempotente()throws Exception{
  String id=UUID.randomUUID().toString();String body="{\"requestId\":\""+id+"\",\"seed\":42}";
  for(int i=0;i<2;i++)mvc.perform(post("/api/af/training").with(httpBasic("gestor","gestor-af-2026")).contentType("application/json").content(body)).andExpect(status().isAccepted()).andExpect(jsonPath("$.id").value(id)).andExpect(jsonPath("$.status").value("PENDENTE_PUBLICACAO"));
  mvc.perform(get("/api/af/training/"+id).with(httpBasic("gestor","gestor-af-2026"))).andExpect(status().isOk());
 }
 @Test void planoExigeConsentimentoRestringeEscopoEPermiteRevogacao()throws Exception{
  when(ai.retrieve(anyString())).thenReturn(Map.of("documents",List.of(Map.of("id","fonte-1","courseId","java-rest","courseTitle","Java"))));
  when(ai.explain(anyString(),anyMap(),anyBoolean())).thenReturn(Map.of("text","Orientação de teste","generated",false,"mode","TEST"));
  var result=mvc.perform(post("/api/af/plans").with(httpBasic("aluno","aluno-af-2026")).contentType("application/json").content("{\"objective\":\"Java REST\"}")).andExpect(status().isOk()).andReturn();
  String id=json.readTree(result.getResponse().getContentAsString()).get("id").asText();String prefix="/api/af/plans/"+id;
  mvc.perform(post(prefix+"/complete").with(httpBasic("aluno","aluno-af-2026")).contentType("application/json").content("{\"courseId\":\"java-rest\"}")).andExpect(status().isBadRequest());
  mvc.perform(post(prefix+"/authorize").with(httpBasic("aluno","aluno-af-2026")).contentType("application/json").content("{\"authorized\":false}")).andExpect(status().isBadRequest());
  mvc.perform(post(prefix+"/authorize").with(httpBasic("outra","outra-af-2026")).contentType("application/json").content("{\"authorized\":true}")).andExpect(status().isNotFound());
  mvc.perform(post(prefix+"/authorize").with(httpBasic("aluno","aluno-af-2026")).contentType("application/json").content("{\"authorized\":true}")).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("AUTORIZADO"));
  mvc.perform(post(prefix+"/complete").with(httpBasic("aluno","aluno-af-2026")).contentType("application/json").content("{\"courseId\":\"fora-do-plano\"}")).andExpect(status().isBadRequest());
  for(int i=0;i<2;i++)mvc.perform(post(prefix+"/complete").with(httpBasic("aluno","aluno-af-2026")).contentType("application/json").content("{\"courseId\":\"java-rest\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.audit.length()").value(3));
  mvc.perform(post(prefix+"/revoke").with(httpBasic("aluno","aluno-af-2026"))).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("REVOGADO"));
  mvc.perform(post(prefix+"/complete").with(httpBasic("aluno","aluno-af-2026")).contentType("application/json").content("{\"courseId\":\"java-rest\"}")).andExpect(status().isBadRequest());
 }
 @Test void dadosPessoaisNaoSaoEnviadosAoMl()throws Exception{
  when(ai.classify(any())).thenReturn(Map.of("level","iniciante","probabilities",Map.of("iniciante",1.0)));
  mvc.perform(post("/api/af/assessments").with(httpBasic("aluno","aluno-af-2026")).contentType("application/json").content("{\"months\":12,\"courses\":4,\"grade\":8,\"hours\":6}")).andExpect(status().isOk());
  verify(ai).classify(new Competence(12,4,8,6));
  mvc.perform(get("/api/af/history/assessment").with(httpBasic("outra","outra-af-2026"))).andExpect(jsonPath("$.length()").value(0));
 }
 @Test void dominioBloqueiaOutroDono(){assertThrows(SecurityException.class,()->PlanPolicy.authorize("a","b","PROPOSTO",true));assertThrows(IllegalArgumentException.class,()->PlanPolicy.authorize("a","a","REVOGADO",true));}
 @Test void cadastroDeCursosExigeGestorEPermiteConsulta()throws Exception{
  String body="{\"title\":\"Curso de teste\",\"description\":\"Descrição de teste\"}";
  mvc.perform(post("/api/af/courses").with(httpBasic("aluno","aluno-af-2026")).contentType("application/json").content(body)).andExpect(status().isForbidden());
  mvc.perform(post("/api/af/courses").with(httpBasic("gestor","gestor-af-2026")).contentType("application/json").content(body)).andExpect(status().isCreated());
  mvc.perform(get("/api/af/courses").with(httpBasic("aluno","aluno-af-2026"))).andExpect(status().isOk()).andExpect(jsonPath("$[?(@.courseTitle == 'Curso de teste')]").exists());
 }
}
