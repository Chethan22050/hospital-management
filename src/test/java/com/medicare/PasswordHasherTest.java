package com.medicare;

import static org.junit.jupiter.api.Assertions.*;

import com.medicare.security.PasswordHasher;
import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void hashAndVerifyShouldSucceedWithValidPassword() {
        String hash = PasswordHasher.hash("Patient@123");
        assertNotNull(hash);
        assertTrue(hash.contains(":"));
        assertTrue(PasswordHasher.verify("Patient@123", hash));
    }

    @Test
    void verifyShouldFailWithWrongPassword() {
        String hash = PasswordHasher.hash("Doctor@123");
        assertFalse(PasswordHasher.verify("WrongPass1", hash));
        assertFalse(PasswordHasher.verify("", hash));
        assertFalse(PasswordHasher.verify("Doctor@123", "malformed"));
    }

    @Test
    void samePasswordShouldProduceUniqueSaltedHashes() {
        String h1 = PasswordHasher.hash("Admin@123");
        String h2 = PasswordHasher.hash("Admin@123");
        assertNotEquals(h1, h2);
        assertTrue(PasswordHasher.verify("Admin@123", h1));
        assertTrue(PasswordHasher.verify("Admin@123", h2));
    }
}
