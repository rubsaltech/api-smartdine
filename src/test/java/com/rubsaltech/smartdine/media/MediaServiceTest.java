package com.rubsaltech.smartdine.media;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class MediaServiceTest {

    private static byte[] bytes(int... b) {
        byte[] out = new byte[b.length];
        for (int i = 0; i < b.length; i++) {
            out[i] = (byte) b[i];
        }
        return out;
    }

    @Test
    void detectsRealImageFormatsFromBytes() {
        assertThat(MediaService.detectImageType(bytes(0xFF, 0xD8, 0xFF, 0xE0, 0))).isEqualTo("image/jpeg");
        assertThat(MediaService.detectImageType(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0))).isEqualTo("image/png");
        assertThat(MediaService.detectImageType("GIF89a....".getBytes(StandardCharsets.US_ASCII))).isEqualTo("image/gif");
        assertThat(MediaService.detectImageType("RIFF\0\0\0\0WEBPVP8 ".getBytes(StandardCharsets.US_ASCII))).isEqualTo("image/webp");
    }

    @Test
    void rejectsNonImagesAndSvg() {
        assertThat(MediaService.detectImageType("<svg xmlns=\"http://www.w3.org/2000/svg\"/>".getBytes(StandardCharsets.UTF_8))).isNull();
        assertThat(MediaService.detectImageType("%PDF-1.7".getBytes(StandardCharsets.US_ASCII))).isNull();
        assertThat(MediaService.detectImageType(new byte[0])).isNull();
        assertThat(MediaService.detectImageType("RIFF\0\0\0\0WAVEfmt ".getBytes(StandardCharsets.US_ASCII))).isNull();
    }

    @Test
    void cleansFileNames() {
        assertThat(MediaService.cleanFileName("C:\\Users\\me\\Pictures\\burger.jpg")).isEqualTo("burger.jpg");
        assertThat(MediaService.cleanFileName("../../etc/pizza.png")).isEqualTo("pizza.png");
        assertThat(MediaService.cleanFileName(null)).isEqualTo("image");
        assertThat(MediaService.cleanFileName("   ")).isEqualTo("image");
    }
}
