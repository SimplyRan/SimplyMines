package me.simplyran.simplymines.texturepack;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;

public final class PackSource {

    private final byte[] zip;
    private final String stamp;
    private final boolean includeShader;
    private PackContents contents;

    PackSource(byte @NotNull [] zip, @NotNull String sha1, boolean includeShader) {
        this.zip = zip;
        this.includeShader = includeShader;
        this.stamp = sha1 + (includeShader ? ":shader" : ":plain") + ":hint";
    }

    @NotNull
    public String stamp() {
        return stamp;
    }

    @NotNull
    public synchronized PackContents contents() throws IOException {
        if (contents == null) contents = PackContents.read(zip, includeShader);
        return contents;
    }
}
