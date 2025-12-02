package security;

import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;

public interface PasswordEncoder {
    String hashPassword(String password) throws NoSuchAlgorithmException, InvalidKeySpecException;

    boolean verifyPassword(String password, String stored) throws Exception;
}
