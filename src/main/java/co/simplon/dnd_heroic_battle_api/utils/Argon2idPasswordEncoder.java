package co.simplon.dnd_heroic_battle_api.utils;

import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;
import org.bouncycastle.util.encoders.Hex;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

public class Argon2idPasswordEncoder implements PasswordEncoder {
    final char separator = '$';
    int saltLength = 128;
    int iteration = 3;
    int memLimit = 66536;
    int hashLength = 256;
    int parallelism = 4;

    public Argon2idPasswordEncoder(int parallelism, int hashLength, int memLimit, int iteration, int saltLength) {
        this.parallelism = parallelism;
        this.hashLength = hashLength;
        this.memLimit = memLimit;
        this.iteration = iteration;
        this.saltLength = saltLength;
    }

    @Override
    public @Nullable String encode(@Nullable CharSequence rawPassword) {
        assert rawPassword != null;
        byte[] salt = generateRandomBytesSalt(saltLength);
        Argon2Parameters.Builder builder = getBuilder(iteration, parallelism, memLimit, salt);
        Argon2BytesGenerator generator = new Argon2BytesGenerator();
        generator.init(builder.build());
        byte[] result = new byte[hashLength];
        generator.generateBytes(rawPassword.toString().getBytes(StandardCharsets.UTF_8), result, 0, result.length);
        String saltString = Hex.toHexString(salt);
        String hashString = Hex.toHexString(result);
        return builtFinalString(saltString, hashString);
    }

    private @NonNull String builtFinalString(String saltString, String hexString) {
        return separator +
                "argon2id" +
                separator +
                "v=19" +
                separator +
                "m=" + memLimit +
                ",t=" + iteration +
                ",p=" + parallelism +
                separator +
                saltString +
                separator +
                hexString;
    }

    @Override
    public boolean matches(@Nullable CharSequence rawPassword, @Nullable String encodedPassword) {
        String[] splited = encodedPassword.split("\\$");
        String saltString = splited[4];
        String hashPassword = splited[5];
        String param = splited[3];
        int memLimit = Integer.parseInt(param.split(",")[0].replace("m=", ""));
        int iter = Integer.parseInt(param.split(",")[1].replace("t=", ""));
        int parallel = Integer.parseInt(param.split(",")[2].replace("p=", ""));
        byte[] salt = Hex.decode(saltString);
        Argon2Parameters.Builder builder = getBuilder(iter, parallel, memLimit, salt);
        Argon2BytesGenerator verify = new Argon2BytesGenerator();
        verify.init(builder.build());
        assert rawPassword != null;
        byte[] testHash = new byte[hashLength];
        verify.generateBytes(rawPassword.toString().getBytes(StandardCharsets.UTF_8), testHash, 0, testHash.length);
        return MessageDigest.isEqual(Hex.decode(hashPassword), testHash);
    }

    private byte[] generateRandomBytesSalt(int saltLength) {
        SecureRandom secureRandom = new SecureRandom();
        byte[] salt = new byte[saltLength];
        secureRandom.nextBytes(salt);
        return salt;
    }

    private Argon2Parameters.Builder getBuilder(int iteration, int parallelism, int memLimit, byte[] salt) {
        return new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withIterations(iteration)
                .withParallelism(parallelism)
                .withMemoryAsKB(memLimit)
                .withSalt(salt);
    }
}
