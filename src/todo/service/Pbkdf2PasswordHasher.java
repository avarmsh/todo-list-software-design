package todo.service;

import todo.model.PasswordHash;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class Pbkdf2PasswordHasher implements PasswordHasher {
    @Override
    public PasswordHash hash(String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return new PasswordHash(Base64.getEncoder().encodeToString(salt), derive(password, salt));
    }

    @Override
    public boolean matches(String password, PasswordHash stored) {
        String actual = derive(password, Base64.getDecoder().decode(stored.salt()));
        return MessageDigest.isEqual(actual.getBytes(), stored.hash().getBytes());
    }

    private String derive(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 65536, 256);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return Base64.getEncoder().encodeToString(factory.generateSecret(spec).getEncoded());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
