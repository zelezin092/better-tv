package br.tv.agente;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.interfaces.RSAPublicKey;

import javax.crypto.Cipher;

/**
 * The API key, stored only as text encrypted for a key pair that Android's keystore keeps. The PC encrypts it
 * with the public half, so it never crosses the network or sits on this TV in the clear.
 */
final class KeyVault {
    private static final String ALIAS = "agente";
    private static final String CIPHER = "RSA/ECB/OAEPWithSHA-1AndMGF1Padding";

    private KeyVault() { }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("chave", Context.MODE_PRIVATE);
    }

    private static KeyStore store() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (!ks.containsAlias(ALIAS)) {
            KeyPairGenerator g = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, "AndroidKeyStore");
            g.initialize(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_DECRYPT).setKeySize(2048)
                    .setDigests(KeyProperties.DIGEST_SHA1)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP).build());
            g.generateKeyPair();
        }
        return ks;
    }

    /** "modulus:exponent" in Base64, for the script on the PC. */
    static String publicKey() throws Exception {
        RSAPublicKey k = (RSAPublicKey) store().getCertificate(ALIAS).getPublicKey();
        byte[] m = k.getModulus().toByteArray();
        if (m[0] == 0) m = java.util.Arrays.copyOfRange(m, 1, m.length);
        return Base64.encodeToString(m, Base64.NO_WRAP) + ":"
                + Base64.encodeToString(k.getPublicExponent().toByteArray(), Base64.NO_WRAP);
    }

    /** Where the key is kept, and where version 1.4 and earlier kept the one for Claude. */
    private static final String SLOT = "gemini", OLD = "v";

    static boolean looksRight(String key) { return key.matches("(AIza|AQ\\.)[A-Za-z0-9._-]{16,190}"); }

    static boolean save(Context c, String encrypted) {
        try {
            if (!looksRight(decrypt(encrypted))) return false;
        } catch (Exception e) {
            return false;
        }
        return prefs(c).edit().putString(SLOT, encrypted).commit();
    }

    static boolean has(Context c) { return prefs(c).contains(SLOT); }

    static void remove(Context c) { prefs(c).edit().remove(SLOT).commit(); }

    static String read(Context c) throws Exception { return decrypt(prefs(c).getString(SLOT, "")); }

    static boolean hasOld(Context c) { return prefs(c).contains(OLD); }

    static void removeOld(Context c) { prefs(c).edit().remove(OLD).commit(); }

    private static String decrypt(String encrypted) throws Exception {
        Cipher cipher = Cipher.getInstance(CIPHER);
        cipher.init(Cipher.DECRYPT_MODE, (PrivateKey) store().getKey(ALIAS, null));
        return new String(cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }
}
