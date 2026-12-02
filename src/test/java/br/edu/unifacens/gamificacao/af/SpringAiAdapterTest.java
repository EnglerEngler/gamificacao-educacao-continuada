package br.edu.unifacens.gamificacao.af;

import br.edu.unifacens.gamificacao.af.adapter.IntelligenceAdapter;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class SpringAiAdapterTest {
 @Test void agenteConsultaSomenteFerramentaAutorizada() throws Exception {
  HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  var requests=new java.util.ArrayList<String>();
  server.createContext("/v1/chat/completions",exchange->{
   requests.add(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
   String message=requests.size()==1?"{\"role\":\"assistant\",\"content\":null,\"tool_calls\":[{\"id\":\"call_1\",\"type\":\"function\",\"function\":{\"name\":\"consultarCursosAutorizados\",\"arguments\":\"{}\"}}]}":"{\"role\":\"assistant\",\"content\":\"Consulte GUIA-JAVA-02.\"}";
   String finish=requests.size()==1?"tool_calls":"stop";
   byte[] response=("{\"id\":\"test\",\"object\":\"chat.completion\",\"created\":1,\"model\":\"test\",\"choices\":[{\"index\":0,\"message\":"+message+",\"finish_reason\":\""+finish+"\"}],\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":10,\"total_tokens\":20}}").getBytes(StandardCharsets.UTF_8);
   exchange.getResponseHeaders().set("Content-Type","application/json");exchange.sendResponseHeaders(200,response.length);exchange.getResponseBody().write(response);exchange.close();
  });
  server.start();
  try {
   var adapter=new IntelligenceAdapter("http://127.0.0.1:1","test","test","http://127.0.0.1:"+server.getAddress().getPort(),"test");
   var output=adapter.explain("Java",Map.of("documents",java.util.List.of(Map.of("id","GUIA-JAVA-02"))),true);
   assertEquals(true,output.get("generated"));assertEquals("SPRING_AI_AGENT",output.get("mode"));
   assertEquals(2,requests.size());assertTrue(requests.get(1).contains("GUIA-JAVA-02"));
  } finally {server.stop(0);}
 }
 @Test void springAiUsaContratoDeProvedorSimulado() throws Exception {
  HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  server.createContext("/v1/chat/completions",exchange->{
   byte[] response=("{\"id\":\"test\",\"object\":\"chat.completion\",\"created\":1,\"model\":\"test\",\"choices\":[{\"index\":0,\"message\":{\"role\":\"assistant\",\"content\":\"Estude Java pela fonte GUIA-JAVA-02.\"},\"finish_reason\":\"stop\"}],\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":10,\"total_tokens\":20}}").getBytes(StandardCharsets.UTF_8);
   exchange.getRequestBody().readAllBytes();exchange.getResponseHeaders().set("Content-Type","application/json");exchange.sendResponseHeaders(200,response.length);exchange.getResponseBody().write(response);exchange.close();
  });
  server.start();
  try {
   var adapter=new IntelligenceAdapter("http://127.0.0.1:1","test","test","http://127.0.0.1:"+server.getAddress().getPort(),"test");
   var output=adapter.explain("Java",Map.of("documents",java.util.List.of(Map.of("id","GUIA-JAVA-02"))),false);
   assertEquals(true,output.get("generated"));
   assertEquals("SPRING_AI_RAG",output.get("mode"));
   assertTrue(output.get("text").toString().contains("GUIA-JAVA-02"));
  } finally {server.stop(0);}
 }
}
