package de.marcel1853.crazypc.accel;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.LuaError;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.zip.CRC32;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Rechenarbeit des Beschleunigers. Bytes kommen immer als Base64 oder Hex heraus, damit sie in jede Textdatei passen. */
final class Crunch {
    private Crunch() {
    }

    static final SecureRandom RANDOM = new SecureRandom();
    private static final int SALT = 16, IV = 12, ROUNDS = 20_000;

    private static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------ Prüfsummen

    private static MessageDigest digest(String algo) throws Exception {
        return MessageDigest.getInstance(switch (algo.toLowerCase(Locale.ROOT)) {
            case "sha256" -> "SHA-256";
            case "sha512" -> "SHA-512";
            case "sha1" -> "SHA-1";
            case "md5" -> "MD5";
            default -> throw new LuaError(tr("Unbekanntes Verfahren: ") + algo + " (sha256, sha512, sha1, md5, crc32)");
        });
    }

    static String hash(String text, String algo) throws Exception {
        return hash(new ByteArrayInputStream(bytes(text)), algo);
    }

    static String hashFile(Path file, String algo) throws Exception {
        try (InputStream in = Files.newInputStream(file)) {
            return hash(in, algo);
        }
    }

    private static String hash(InputStream in, String algo) throws Exception {
        boolean crc = algo.equalsIgnoreCase("crc32");
        CRC32 sum = new CRC32();
        MessageDigest md = crc ? null : digest(algo);
        byte[] buf = new byte[65536];
        for (int n; (n = in.read(buf)) > 0; ) {
            if (crc) sum.update(buf, 0, n);
            else md.update(buf, 0, n);
        }
        return crc ? String.format("%08x", sum.getValue()) : HexFormat.of().formatHex(md.digest());
    }

    static String hmac(String text, String key) throws Exception {
        if (key.isEmpty()) throw new LuaError(tr("Schlüssel fehlt"));
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(bytes(key), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(bytes(text)));
    }

    // ------------------------------------------------------------------ Verschlüsseln (AES-GCM, Schlüssel aus Passwort)

    private static Cipher cipher(int mode, String key, byte[] salt, byte[] iv) throws Exception {
        if (key.isEmpty()) throw new LuaError(tr("Schlüssel fehlt"));
        byte[] k = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(key.toCharArray(), salt, ROUNDS, 256)).getEncoded();
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(mode, new SecretKeySpec(k, "AES"), new GCMParameterSpec(128, iv));
        return c;
    }

    static String encrypt(String text, String key) throws Exception {
        byte[] salt = new byte[SALT], iv = new byte[IV];
        RANDOM.nextBytes(salt);
        RANDOM.nextBytes(iv);
        byte[] data = cipher(Cipher.ENCRYPT_MODE, key, salt, iv).doFinal(bytes(text));
        return Base64.getEncoder().encodeToString(ByteBuffer.allocate(SALT + IV + data.length).put(salt).put(iv).put(data).array());
    }

    static String decrypt(String text, String key) throws Exception {
        byte[] all = base64(text);
        if (all.length < SALT + IV + 16) throw new IOException(tr("Ungültige Daten"));
        ByteBuffer in = ByteBuffer.wrap(all);
        byte[] salt = new byte[SALT], iv = new byte[IV], data = new byte[all.length - SALT - IV];
        in.get(salt).get(iv).get(data);
        try {
            return new String(cipher(Cipher.DECRYPT_MODE, key, salt, iv).doFinal(data), StandardCharsets.UTF_8);
        } catch (AEADBadTagException e) {
            throw new IOException(tr("Falscher Schlüssel oder veränderte Daten"));
        }
    }

    static String token(int bytes) {
        byte[] b = new byte[bytes];
        RANDOM.nextBytes(b);
        return HexFormat.of().formatHex(b);
    }

    // ------------------------------------------------------------------ Base64 und Packen

    private static byte[] base64(String text) throws IOException {
        try {
            return Base64.getMimeDecoder().decode(text);
        } catch (IllegalArgumentException e) {
            throw new IOException(tr("Ungültige Daten"));
        }
    }

    static String encode(String text) {
        return Base64.getEncoder().encodeToString(bytes(text));
    }

    static String decode(String text) throws IOException {
        return new String(base64(text), StandardCharsets.UTF_8);
    }

    static String compress(String text) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(out)) {
            gz.write(bytes(text));
        }
        return Base64.getEncoder().encodeToString(out.toByteArray());
    }

    static String decompress(String text) throws IOException {
        byte[] out;
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(base64(text)))) {
            // Nie mehr entpacken als erlaubt: ein winziges Paket kann riesig werden
            out = in.readNBytes(Accelerator.MAX_TEXT + 1);
        } catch (IOException e) {
            throw new IOException(tr("Ungültige Daten"));
        }
        if (out.length > Accelerator.MAX_TEXT) throw new LuaError("decompress" + tr(": Text zu lang"));
        return new String(out, StandardCharsets.UTF_8);
    }
}
