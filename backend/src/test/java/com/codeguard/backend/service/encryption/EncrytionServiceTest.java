package com.codeguard.backend.service.encryption;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

public class EncrytionServiceTest {

    private AesGcmEncryption encryptionService;

    @BeforeEach
    void setUp() {
        encryptionService = new AesGcmEncryption();
        byte[] rawKey = new byte[32];
        for (int i = 0; i < rawKey.length; i++) {
            rawKey[i] = (byte) (i + 1);
        }
        String base64Key = Base64.getEncoder().encodeToString(rawKey);
        ReflectionTestUtils.setField(encryptionService, "encryptionKey", base64Key);
    }

    @Test
    public void checkencryptdecrypt() {
        String secret = "WebHookSecret";
        String encrypt = encryptionService.encrypt(secret);
        String decrypt = encryptionService.decrypt(encrypt);

        assertEquals(secret, decrypt);
    }

    @Test
    void encryptProducesDistinctCiphertextsForSamePlaintext() {
        String secret = "WebHookSecret";
        String first = encryptionService.encrypt(secret);
        String second = encryptionService.encrypt(secret);

        assertNotEquals(first, second);
        assertEquals(secret, encryptionService.decrypt(first));
        assertEquals(secret, encryptionService.decrypt(second));
    }

    @Test
    void invalidKeyLengthThrowsIllegalStateException() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[16]);
        ReflectionTestUtils.setField(encryptionService, "encryptionKey", shortKey);

        assertThrows(IllegalStateException.class, () -> encryptionService.encrypt("secret"));
    }

    @Test
    void tamperedCiphertextThrowsIllegalStateException() {
        String encrypted = encryptionService.encrypt("WebHookSecret");
        byte[] decoded = Base64.getDecoder().decode(encrypted);
        decoded[decoded.length - 1] ^= 0xFF;
        String tampered = Base64.getEncoder().encodeToString(decoded);

        assertThrows(IllegalStateException.class, () -> encryptionService.decrypt(tampered));
    }
}
