import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Builds Infiniti InTouch "App Garage" .epk packages.
 *
 * Format (v2), as documented by the community project bugjosh/appgarage-dash (MIT) and
 * checked against a working third-party .epk:
 *
 *   ".epk" | u16 version=2 | u16 payloadType=2 | u16 blockCount | u16 keySize (=128)
 *   256-byte field: RSA/PKCS#1 v1.5 encryption of a 20-byte ASCII data key, zero padded
 *   per block: 128-byte zero-padded file name | s32 length | AES-256-CBC(PKCS5) data
 *
 * The AES key is the 20-byte data key zero-padded to 32 bytes; the IV is fixed
 * (01 23 45 67 89 ab cd ef + 8 zero bytes). There is no signature: building needs only
 * the head unit's public OBU certificate.
 *
 * Usage:
 *   java tools/EpkTool.java build  <cert.pem> <out.epk> <file> [file...]
 *   java tools/EpkTool.java info   <in.epk>
 *   java tools/EpkTool.java selftest
 */
public class EpkTool {
    static final byte[] MAGIC = {'.', 'e', 'p', 'k'};
    static final byte[] IV = {0x01, 0x23, 0x45, 0x67, (byte) 0x89, (byte) 0xab, (byte) 0xcd, (byte) 0xef, 0, 0, 0, 0, 0, 0, 0, 0};

    public static void main(String[] a) throws Exception {
        if (a.length >= 4 && a[0].equals("build")) {
            PublicKey pub = loadCert(new File(a[1]));
            File[] in = new File[a.length - 3];
            for (int i = 3; i < a.length; i++) in[i - 3] = new File(a[i]);
            byte[] epk = build(pub, in);
            Files.write(new File(a[2]).toPath(), epk);
            System.out.println("built " + a[2] + " (" + epk.length + " bytes, " + in.length + " block(s))");
            info(epk);
        } else if (a.length == 2 && a[0].equals("info")) {
            info(Files.readAllBytes(new File(a[1]).toPath()));
        } else if (a.length == 1 && a[0].equals("selftest")) {
            selftest();
        } else {
            System.err.println("usage: build <cert.pem> <out.epk> <file...> | info <in.epk> | selftest");
            System.exit(2);
        }
    }

    static PublicKey loadCert(File pem) throws Exception {
        try (FileInputStream in = new FileInputStream(pem)) {
            X509Certificate c = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(in);
            return c.getPublicKey();
        }
    }

    static byte[] build(PublicKey pub, File... files) throws Exception {
        SecureRandom rnd = new SecureRandom();
        byte[] dk = new byte[20];
        String hex = "0123456789abcdef";
        for (int i = 0; i < dk.length; i++) dk[i] = (byte) hex.charAt(rnd.nextInt(16));   // ASCII hex, like uuid4().hex[:20]
        Cipher rsa = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        rsa.init(Cipher.ENCRYPT_MODE, pub);
        byte[] encKey = rsa.doFinal(dk);
        if (encKey.length > 256) throw new IOException("RSA key too large: " + encKey.length);

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bos);
        out.write(MAGIC);
        out.writeShort(2);                 // version
        out.writeShort(2);                 // payload type
        out.writeShort(files.length);      // block count
        out.writeShort(encKey.length);     // key size
        out.write(Arrays.copyOf(encKey, 256));
        Cipher aes = Cipher.getInstance("AES/CBC/PKCS5Padding");
        aes.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(Arrays.copyOf(dk, 32), "AES"), new IvParameterSpec(IV));
        for (File f : files) {
            byte[] name = f.getName().getBytes(StandardCharsets.US_ASCII);
            if (name.length > 128) throw new IOException("file name longer than 128 bytes: " + f.getName());
            byte[] ct = aes.doFinal(Files.readAllBytes(f.toPath()));
            out.write(Arrays.copyOf(name, 128));
            out.writeInt(ct.length);
            out.write(ct);
        }
        out.flush();
        return bos.toByteArray();
    }

    /** Decrypts an .epk. Needs the private key, so only usable in the self-test. */
    static byte[][] parse(byte[] epk, PrivateKey priv, String[] namesOut) throws Exception {
        ByteBuffer b = ByteBuffer.wrap(epk);
        byte[] m = new byte[4];
        b.get(m);
        if (!Arrays.equals(m, MAGIC)) throw new IOException("bad magic");
        int ver = b.getShort(), type = b.getShort(), count = b.getShort(), ks = b.getShort();
        if (ver != 2) throw new IOException("version " + ver);
        byte[] kf = new byte[256];
        b.get(kf);
        Cipher rsa = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        rsa.init(Cipher.DECRYPT_MODE, priv);
        byte[] dk = rsa.doFinal(kf, 0, ks);
        Cipher aes = Cipher.getInstance("AES/CBC/PKCS5Padding");
        aes.init(Cipher.DECRYPT_MODE, new SecretKeySpec(Arrays.copyOf(dk, 32), "AES"), new IvParameterSpec(IV));
        byte[][] out = new byte[count][];
        for (int i = 0; i < count; i++) {
            byte[] nm = new byte[128];
            b.get(nm);
            int n = 0;
            while (n < 128 && nm[n] != 0) n++;
            if (namesOut != null) namesOut[i] = new String(nm, 0, n, StandardCharsets.US_ASCII);
            byte[] ct = new byte[b.getInt()];
            b.get(ct);
            out[i] = aes.doFinal(ct);
        }
        if (type != 2) System.out.println("note: payload type " + type);
        return out;
    }

    /** Prints the header of an .epk and checks that its lengths add up. */
    static void info(byte[] epk) throws IOException {
        ByteBuffer b = ByteBuffer.wrap(epk);
        byte[] m = new byte[4];
        b.get(m);
        int ver = b.getShort(), type = b.getShort(), count = b.getShort(), ks = b.getShort();
        System.out.println("  magic=" + new String(m, StandardCharsets.US_ASCII) + " version=" + ver + " type=" + type
                + " blocks=" + count + " keySize=" + ks);
        b.position(b.position() + 256);
        for (int i = 0; i < count; i++) {
            byte[] nm = new byte[128];
            b.get(nm);
            int n = 0;
            while (n < 128 && nm[n] != 0) n++;
            int len = b.getInt();
            System.out.println("  block " + i + ": " + new String(nm, 0, n, StandardCharsets.US_ASCII) + " (" + len
                    + " bytes, multiple of 16: " + (len % 16 == 0) + ")");
            b.position(b.position() + len);
        }
        boolean ok = Arrays.equals(m, MAGIC) && ver == 2 && b.position() == epk.length;
        System.out.println("  structure " + (ok ? "OK" : "INVALID") + " (" + epk.length + " bytes)");
        if (!ok) throw new IOException("invalid .epk structure");
    }

    /** Round trip with a throwaway RSA-1024 key pair: build with the public key, parse with the private one. */
    static void selftest() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(1024);
        KeyPair kp = g.generateKeyPair();
        File tmp = File.createTempFile("epk-selftest", ".apk");
        tmp.deleteOnExit();
        byte[] payload = new byte[100003];
        new SecureRandom().nextBytes(payload);
        try (FileOutputStream f = new FileOutputStream(tmp)) { f.write(payload); }
        byte[] epk = build(kp.getPublic(), tmp);
        info(epk);
        String[] names = new String[1];
        byte[][] back = parse(epk, kp.getPrivate(), names);
        boolean ok = back.length == 1 && Arrays.equals(back[0], payload) && names[0].equals(tmp.getName());
        System.out.println("selftest round trip: " + (ok ? "PASS" : "FAIL"));
        if (!ok) System.exit(1);
    }
}
