package br.edu.unifacens.gamificacao.af.domain;
public final class PlanPolicy {
 private PlanPolicy() {}
 public static void authorize(String owner,String actor,String state,boolean consent) {
  if (!owner.equals(actor)) throw new SecurityException("Plano pertence a outro colaborador");
  if (!consent) throw new IllegalArgumentException("É necessária autorização explícita");
  if (!"PROPOSTO".equals(state)&&!"AUTORIZADO".equals(state)) throw new IllegalArgumentException("Plano não pode mais ser autorizado");
 }
 public static void complete(String state) {
  if (!"AUTORIZADO".equals(state)) throw new IllegalArgumentException("Autorize o plano antes de acompanhar suas atividades");
 }
}
