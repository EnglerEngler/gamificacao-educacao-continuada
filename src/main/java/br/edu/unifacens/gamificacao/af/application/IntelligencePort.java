package br.edu.unifacens.gamificacao.af.application;
import br.edu.unifacens.gamificacao.af.domain.Competence;
import java.util.Map;
public interface IntelligencePort {
 Map<String,Object> classify(Competence features);
 Map<String,Object> retrieve(String objective);
 Map<String,Object> explain(String objective,Map<String,Object> context,boolean agent);
}
