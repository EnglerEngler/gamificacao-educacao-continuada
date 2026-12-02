package br.edu.unifacens.gamificacao.af.domain;
/** Apenas atributos técnicos; nome, e-mail e instituição não são enviados ao ML. */
public record Competence(double months, int courses, double grade, double hours) {
 public Competence {
  if (!Double.isFinite(months)||!Double.isFinite(grade)||!Double.isFinite(hours)||months<0||months>600||courses<0||courses>500||grade<0||grade>10||hours<0||hours>80)
   throw new IllegalArgumentException("Informe experiência 0–600 meses, cursos 0–500, nota 0–10 e horas 0–80.");
 }
}
