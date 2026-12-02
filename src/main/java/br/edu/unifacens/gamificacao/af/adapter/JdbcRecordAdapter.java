package br.edu.unifacens.gamificacao.af.adapter;
import br.edu.unifacens.gamificacao.af.application.RecordPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.*;
@Repository @Profile("af")
public class JdbcRecordAdapter implements RecordPort {
 private final JdbcTemplate db; private final ObjectMapper json;
 public JdbcRecordAdapter(JdbcTemplate db,ObjectMapper json) {
  this.db=db;this.json=json;
  db.execute("create table if not exists af_records(kind varchar(32) not null,id varchar(36) not null,owner varchar(120) not null,payload text not null,primary key(kind,id))");
  db.execute("create index if not exists idx_af_owner on af_records(kind,owner)");
 }
 private String encode(Map<String,Object> value){try{return json.writeValueAsString(value);}catch(Exception e){throw new IllegalStateException(e);}}
 private Map<String,Object> decode(String value){try{return json.readValue(value,new TypeReference<LinkedHashMap<String,Object>>(){});}catch(Exception e){throw new IllegalStateException(e);}}
 public void create(String kind,String id,String owner,Map<String,Object> value){db.update("insert into af_records(kind,id,owner,payload) values(?,?,?,?)",kind,id,owner,encode(value));}
 public Map<String,Object> get(String kind,String id,String owner){return find(kind,id,owner,"");}
 public Map<String,Object> lock(String kind,String id,String owner){return find(kind,id,owner," for update");}
 private Map<String,Object> find(String kind,String id,String owner,String lock){var rows=db.query("select payload from af_records where kind=? and id=? and owner=?"+lock,(r,n)->decode(r.getString(1)),kind,id,owner);if(rows.isEmpty())throw new NoSuchElementException("Registro não encontrado");return rows.getFirst();}
 public List<Map<String,Object>> list(String kind,String owner){return db.query("select payload from af_records where kind=? and owner=? order by id",(r,n)->decode(r.getString(1)),kind,owner);}
 public boolean compareAndSave(String kind,String id,String owner,Map<String,Object> previous,Map<String,Object> value){return db.update("update af_records set payload=? where kind=? and id=? and owner=? and payload=?",encode(value),kind,id,owner,encode(previous))==1;}
 public void save(String kind,String id,String owner,Map<String,Object> value){if(db.update("update af_records set payload=? where kind=? and id=? and owner=?",encode(value),kind,id,owner)!=1)throw new NoSuchElementException("Registro não encontrado");}
}
