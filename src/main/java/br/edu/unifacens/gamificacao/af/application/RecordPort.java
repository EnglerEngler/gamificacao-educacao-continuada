package br.edu.unifacens.gamificacao.af.application;
import java.util.*;
public interface RecordPort {
 void create(String kind,String id,String owner,Map<String,Object> value);
 Map<String,Object> get(String kind,String id,String owner);
 List<Map<String,Object>> list(String kind,String owner);
 boolean compareAndSave(String kind,String id,String owner,Map<String,Object> previous,Map<String,Object> value);
 void save(String kind,String id,String owner,Map<String,Object> value);
 Map<String,Object> lock(String kind,String id,String owner);
}
