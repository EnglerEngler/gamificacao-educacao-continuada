package br.edu.unifacens.gamificacao.af.adapter;
import org.springframework.web.bind.annotation.*;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClientException;
import java.util.*;
@RestControllerAdvice(basePackageClasses=AfController.class) @Profile("af") @Order(-10)
public class AfErrors {
 @ExceptionHandler(NoSuchElementException.class) ResponseEntity<?> missing(Exception e){return ResponseEntity.status(404).body(Map.of("error","Registro não encontrado para este usuário"));}
 @ExceptionHandler({IllegalArgumentException.class,org.springframework.http.converter.HttpMessageNotReadableException.class}) ResponseEntity<?> invalid(Exception e){return ResponseEntity.badRequest().body(Map.of("error","Dados inválidos ou ação não autorizada no estado atual"));}
 @ExceptionHandler(SecurityException.class) ResponseEntity<?> forbidden(Exception e){return ResponseEntity.status(403).body(Map.of("error","Acesso negado"));}
 @ExceptionHandler(RestClientException.class) ResponseEntity<?> unavailable(Exception e){return ResponseEntity.status(503).body(Map.of("error","Serviço de IA indisponível. Cadastro e solicitações de treinamento continuam disponíveis."));}
}
