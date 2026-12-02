package br.edu.unifacens.gamificacao.af.adapter;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Cache temporário de verificações bem-sucedidas; nunca guarda senhas em texto. */
final class CachedPasswordEncoder implements PasswordEncoder {
 private static final long TTL = TimeUnit.MINUTES.toNanos(2);
 private final BCryptPasswordEncoder delegate = new BCryptPasswordEncoder();
 private final ConcurrentHashMap<String,Long> verified = new ConcurrentHashMap<>();
 private final byte[] secret = new byte[32];
 CachedPasswordEncoder() { new SecureRandom().nextBytes(secret); }
 @Override public String encode(CharSequence raw) { return delegate.encode(raw); }
 @Override public boolean matches(CharSequence raw, String encoded) {
  String key = key(raw, encoded);
  long now = System.nanoTime();
  Long until = verified.get(key);
  if (until != null && now - until < 0) return true;
  boolean valid = delegate.matches(raw, encoded);
  if (valid) {
   if (verified.size() >= 128) verified.clear();
   verified.put(key, now + TTL);
  } else if (until != null) verified.remove(key, until);
  return valid;
 }
 private String key(CharSequence raw, String encoded) {
  try {
   Mac mac = Mac.getInstance("HmacSHA256");
   mac.init(new SecretKeySpec(secret, "HmacSHA256"));
   mac.update(encoded.getBytes(StandardCharsets.UTF_8));
   mac.update((byte)0);
   return Base64.getEncoder().encodeToString(mac.doFinal(raw.toString().getBytes(StandardCharsets.UTF_8)));
  } catch (java.security.GeneralSecurityException e) { throw new IllegalStateException(e); }
 }
}
