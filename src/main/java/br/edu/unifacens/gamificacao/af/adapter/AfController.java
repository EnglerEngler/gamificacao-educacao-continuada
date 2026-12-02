package br.edu.unifacens.gamificacao.af.adapter;
import br.edu.unifacens.gamificacao.af.application.LearningService;
import br.edu.unifacens.gamificacao.af.domain.Competence;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.*;
@RestController @Profile("af") @RequestMapping("/api/af")
public class AfController {
 private final br.edu.unifacens.gamificacao.aluno.application.AlunoService alunos;
 private final LearningService learning;private final TrainingService training;private final br.edu.unifacens.gamificacao.af.application.RecordPort records;private final String token;
 public AfController(br.edu.unifacens.gamificacao.aluno.application.AlunoService alunos,LearningService learning,TrainingService training,br.edu.unifacens.gamificacao.af.application.RecordPort records,@Value("${af.internal-token}")String token){this.alunos=alunos;this.learning=learning;this.training=training;this.records=records;this.token=token;}
 @GetMapping("/collaborators") public Object collaborators(){return alunos.listar("af-demo");}
 @PostMapping("/collaborators") @ResponseStatus(HttpStatus.CREATED) public Object createCollaborator(@jakarta.validation.Valid @RequestBody br.edu.unifacens.gamificacao.aluno.api.CriarAlunoRequest r){return alunos.criar("af-demo",r);}
 @GetMapping("/courses") public Object courses() throws java.io.IOException {try(var in=new org.springframework.core.io.ClassPathResource("af-documents.json").getInputStream()){List<Map<String,Object>> result=new ArrayList<>(new com.fasterxml.jackson.databind.ObjectMapper().readValue(in,new com.fasterxml.jackson.core.type.TypeReference<List<Map<String,Object>>>(){}));result.addAll(records.list("course","system"));return result;}}
 public record Course(@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max=120) String title,@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max=1000) String description){}
 @PostMapping("/courses") @ResponseStatus(HttpStatus.CREATED) public Object createCourse(@jakarta.validation.Valid @RequestBody Course c){String id=UUID.randomUUID().toString();Map<String,Object> course=Map.of("courseId",id,"courseTitle",c.title(),"text",c.description(),"id","CADASTRO-"+id);records.create("course",id,"system",course);return course;}
 public record Objective(String objective){}
 public record Consent(boolean authorized){}
 public record Step(String courseId){}
 public record Training(String requestId,int seed){}
 public record Callback(String status,Map<String,Object> result){}
 @GetMapping("/me") public Map<String,Object> me(Authentication a){return Map.of("username",a.getName(),"roles",a.getAuthorities().stream().map(Object::toString).toList());}
 @PostMapping("/assessments") public Map<String,Object> classify(Authentication a,@RequestBody Competence f){return learning.classify(a.getName(),f);}
 @PostMapping("/recommendations") public Map<String,Object> recommend(Authentication a,@RequestBody Objective o){return learning.recommend(a.getName(),o.objective());}
 @PostMapping("/plans") public Map<String,Object> plan(Authentication a,@RequestBody Objective o){return learning.propose(a.getName(),o.objective());}
 @PostMapping("/plans/{id}/authorize") public Map<String,Object> authorize(Authentication a,@PathVariable String id,@RequestBody Consent c){return learning.authorize(a.getName(),id,c.authorized());}
 @PostMapping("/plans/{id}/complete") public Map<String,Object> complete(Authentication a,@PathVariable String id,@RequestBody Step s){return learning.complete(a.getName(),id,s.courseId());}
 @PostMapping("/plans/{id}/revoke") public Map<String,Object> revoke(Authentication a,@PathVariable String id){return learning.revoke(a.getName(),id);}
 @GetMapping("/history/{kind}") public Object history(Authentication a,@PathVariable String kind){return learning.history(a.getName(),kind);}
 @PostMapping("/training") public ResponseEntity<?> submit(Authentication a,@RequestBody Training t){return ResponseEntity.accepted().body(training.submit(a.getName(),t.requestId(),t.seed()));}
 @GetMapping("/training") public Object jobs(Authentication a){return training.list(a.getName());}
 @GetMapping("/training/{id}") public Object job(Authentication a,@PathVariable String id){return training.owned(a.getName(),id);}
 @PostMapping("/internal/training/{id}") public Object callback(@RequestHeader(value="X-Internal-Token",defaultValue="")String key,@PathVariable String id,@RequestBody Callback c){if(!MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),key.getBytes(StandardCharsets.UTF_8)))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);return training.update(id,c.status(),c.result());}
}
