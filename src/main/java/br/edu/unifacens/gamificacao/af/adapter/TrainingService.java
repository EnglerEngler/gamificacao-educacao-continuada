package br.edu.unifacens.gamificacao.af.adapter;
import br.edu.unifacens.gamificacao.af.application.RecordPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;
@Service @Profile("af")
public class TrainingService {
 private final RecordPort store;private final RabbitTemplate rabbit;private final ObjectMapper json;
 public TrainingService(RecordPort store,RabbitTemplate rabbit,ObjectMapper json){this.store=store;this.rabbit=rabbit;this.json=json;rabbit.setMandatory(true);}
 @Transactional public Map<String,Object> submit(String owner,String id,int seed){if(id==null)throw new IllegalArgumentException("Identificador obrigatório");UUID.fromString(id);if(seed<0||seed>1000000)throw new IllegalArgumentException("Seed inválida");try{return owned(owner,id);}catch(NoSuchElementException e){var j=new LinkedHashMap<String,Object>();j.put("id",id);j.put("owner",owner);j.put("seed",seed);j.put("status","PENDENTE_PUBLICACAO");j.put("progress",0);j.put("at",Instant.now().toString());j.put("updatedAt",Instant.now().toString());j.put("events",new ArrayList<>(List.of(Map.of("status","PENDENTE_PUBLICACAO","at",Instant.now().toString()))));store.create("training",id,"system",j);return j;}}
 public Map<String,Object> owned(String owner,String id){var j=store.get("training",id,"system");if(!owner.equals(j.get("owner")))throw new NoSuchElementException("Solicitação não encontrada");return j;}
 public List<Map<String,Object>> list(String owner){return store.list("training","system").stream().filter(j->owner.equals(j.get("owner"))).sorted(Comparator.comparing(j->j.get("at").toString(),Comparator.reverseOrder())).toList();}
 @Scheduled(fixedDelayString="${af.publish-interval:1000}") public void publish(){for(var j:store.list("training","system")){if(!"PENDENTE_PUBLICACAO".equals(j.get("status")))continue;try{
  var props=new MessageProperties();props.setContentType("application/json");props.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
  var c=new CorrelationData(j.get("id").toString());rabbit.send("","af.training",new Message(json.writeValueAsBytes(Map.of("id",j.get("id"),"seed",j.get("seed"))),props),c);
  if(c.getFuture().get(3,TimeUnit.SECONDS).isAck()&&c.getReturned()==null)markQueued(j.get("id").toString());
 }catch(Exception e){/* A intenção continua no banco; próxima rodada tenta novamente. */break;}}}
 // UPDATE protegido: callback rápido do worker nunca retrocede a situação para FILA.
 @Transactional public void markQueued(String id){synchronized(this){var j=store.get("training",id,"system");if("PENDENTE_PUBLICACAO".equals(j.get("status"))){var previous=new LinkedHashMap<>(j);previous.put("events",new ArrayList<>((List<?>)j.get("events")));event(j,"FILA",5);store.compareAndSave("training",id,"system",previous,j);}}}
 @Transactional public synchronized Map<String,Object> update(String id,String status,Map<String,Object> result){var j=store.lock("training",id,"system");if(List.of("CONCLUIDO","FALHOU").contains(j.get("status")))return j;if(!List.of("EXECUTANDO","CONCLUIDO","FALHOU").contains(status))throw new IllegalArgumentException("Situação inválida");event(j,status,status.equals("EXECUTANDO")?30:100);if(result!=null)j.put("result",result);store.save("training",id,"system",j);return j;}
 @SuppressWarnings("unchecked") private void event(Map<String,Object> j,String status,int progress){j.put("status",status);j.put("progress",progress);j.put("updatedAt",Instant.now().toString());((List<Map<String,Object>>)j.get("events")).add(Map.of("status",status,"at",Instant.now().toString()));}
}
