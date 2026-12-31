import java.io.File;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.util.Arrays;
import java.util.Locale;

/** Validates existing CI signing credentials without printing any secret. */
public class SigningPreflight {
    public static void main(String[] args) {
        if (args.length != 1) {
            fail("Signing preflight requires a keystore path.");
        }
        String alias = System.getenv("ANDROID_KEY_ALIAS");
        String store = System.getenv("ANDROID_KEYSTORE_PASSWORD");
        String key = System.getenv("ANDROID_KEY_PASSWORD");
        if (alias == null || alias.isBlank() || store == null || store.isEmpty()
                || key == null || key.isEmpty()) {
            fail("Missing signing credentials. Check repository Actions secrets.");
        }
        char[] storePassword = store.toCharArray();
        char[] keyPassword = key.toCharArray();
        try {
            KeyStore ks;
            try {
                ks = KeyStore.getInstance(new File(args[0]), storePassword);
            } catch (Exception e) {
                fail("Cannot load keystore: check base64 file, format, or store password.");
                return;
            }
            try {
                if (!ks.isKeyEntry(alias)) {
                    fail("Signing alias is missing or is not a key entry.");
                }
                if (!(ks.getKey(alias, keyPassword) instanceof PrivateKey)
                        || ks.getCertificate(alias) == null) {
                    fail("Alias does not contain a private signing key and certificate.");
                }
            } catch (Exception e) {
                fail("Cannot read private signing key: check key password.");
            }
            String type = ks.getType().toUpperCase(Locale.ROOT);
            if (!type.equals("JKS") && !type.equals("PKCS12")) {
                fail("Unsupported signing keystore format.");
            }
            System.out.println(type);
        } finally {
            Arrays.fill(storePassword, '\0');
            Arrays.fill(keyPassword, '\0');
        }
    }

    private static void fail(String message) {
        System.err.println("::error::" + message);
        System.exit(1);
    }
}
