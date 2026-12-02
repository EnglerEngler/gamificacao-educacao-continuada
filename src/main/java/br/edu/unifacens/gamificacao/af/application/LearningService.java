package br.edu.unifacens.gamificacao.af.application;
import br.edu.unifacens.gamificacao.af.domain.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;
@Service @Profile("af")
public class LearningService {
 private final RecordPort store;private final IntelligencePort ai;
 public LearningService(RecordPort store,IntelligencePort ai){this.store=store;this.ai=ai;}
 public Map<String,Object> classify(String owner,Competence f){var result=new LinkedHashMap<>(ai.classify(f));result.put("id",UUID.randomUUID().toString());result.put("at",Instant.now().toString());result.put("features",f);store.create("assessment",result.get("id").toString(),owner,result);return result;}
 public Map<String,Object> recommend(String owner,String objective){validateObjective(objective);var context=ai.retrieve(objective);var value=new LinkedHashMap<String,Object>();value.put("id",UUID.randomUUID().toString());value.put("at",Instant.now().toString());value.put("objective",objective);value.put("context",context);value.put("guidance",ai.explain(objective,context,false));store.create("recommendation",value.get("id").toString(),owner,value);return value;}
 @SuppressWarnings("unchecked") public Map<String,Object> propose(String owner,String objective){
  validateObjective(objective);var context=ai.retrieve(objective);var docs=(List<Map<String,Object>>)context.get("documents");
  var steps=new ArrayList<Map<String,Object>>();for(var doc:docs){steps.add(new LinkedHashMap<>(Map.of("courseId",doc.get("courseId"),"title",doc.get("courseTitle"),"source",doc.get("id"),"done",false)));}
  if(steps.isEmpty())throw new IllegalArgumentException("Não há fontes para esse objetivo; reformule a consulta");
  var p=new LinkedHashMap<String,Object>();p.put("id",UUID.randomUUID().toString());p.put("owner",owner);p.put("state","PROPOSTO");p.put("objective",objective);p.put("at",Instant.now().toString());p.put("steps",steps);p.put("guidance",ai.explain(objective,context,true));p.put("allowedTools",List.of("consultarCursosAutorizados","registrarAcompanhamentoAposConsentimento"));p.put("audit",new ArrayList<>(List.of(Map.of("action","PROPOSTO","at",Instant.now().toString()))));store.create("plan",p.get("id").toString(),owner,p);return p;
 }
 @Transactional public Map<String,Object> authorize(String owner,String id,boolean consent){var p=store.lock("plan",id,owner);PlanPolicy.authorize(p.get("owner").toString(),owner,p.get("state").toString(),consent);if(!"AUTORIZADO".equals(p.get("state"))){p.put("state","AUTORIZADO");audit(p,"AUTORIZADO_PELO_USUARIO");store.save("plan",id,owner,p);}return p;}
 @SuppressWarnings("unchecked") @Transactional public Map<String,Object> complete(String owner,String id,String course){var p=store.lock("plan",id,owner);PlanPolicy.complete(p.get("state").toString());var steps=(List<Map<String,Object>>)p.get("steps");var s=steps.stream().filter(x->course.equals(x.get("courseId"))).findFirst().orElseThrow(()->new IllegalArgumentException("Curso fora do escopo autorizado"));if(!Boolean.TRUE.equals(s.get("done"))){s.put("done",true);audit(p,"ACOMPANHAMENTO:"+course);store.save("plan",id,owner,p);}return p;}
 @Transactional public Map<String,Object> revoke(String owner,String id){var p=store.lock("plan",id,owner);if(!"REVOGADO".equals(p.get("state"))){p.put("state","REVOGADO");audit(p,"REVOGADO_PELO_USUARIO");store.save("plan",id,owner,p);}return p;}
 @SuppressWarnings("unchecked") private void audit(Map<String,Object> p,String action){((List<Map<String,Object>>)p.get("audit")).add(Map.of("action",action,"at",Instant.now().toString()));}
 public List<Map<String,Object>> history(String owner,String kind){if(!List.of("assessment","recommendation","plan").contains(kind))throw new IllegalArgumentException("Histórico inválido");return store.list(kind,owner);}
 private void validateObjective(String s){if(s==null||s.isBlank()||s.length()>1000)throw new IllegalArgumentException("Objetivo deve ter 1 a 1000 caracteres");}
}
