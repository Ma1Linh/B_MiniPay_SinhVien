package vn.phenikaa.minipay.web;

import org.springframework.security.crypto.password.PasswordEncoder;
import vn.phenikaa.minipay.core.PasswordHasher;

/** Cầu nối PasswordEncoder của Spring với PasswordHasher của lõi (PBKDF2-HMAC-SHA256, có muối). */
public class CorePasswordEncoder implements PasswordEncoder {
    @Override public String encode(CharSequence raw) { return PasswordHasher.hash(raw.toString().toCharArray()); }
    @Override public boolean matches(CharSequence raw, String encoded) { return PasswordHasher.verify(raw.toString().toCharArray(), encoded); }
    @Override public boolean upgradeEncoding(String encoded) { return false; }
}
