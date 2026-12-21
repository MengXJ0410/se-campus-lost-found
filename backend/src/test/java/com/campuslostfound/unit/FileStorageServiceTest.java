package com.campuslostfound.unit;

import com.campuslostfound.common.BusinessException;
import com.campuslostfound.dto.UploadResponse;
import com.campuslostfound.service.FileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 图片上传本地存储与格式识别单元测试。
 */
class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    private FileStorageService storageService;

    @BeforeEach
    void setUp() {
        storageService = new FileStorageService(tempDir.toString());
    }

    private byte[] pngBytes() {
        return new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D};
    }

    @Test
    @DisplayName("合法 PNG 图片应保存到本地并返回 /uploads/images 地址")
    void shouldStorePngImage() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.png", "image/png", pngBytes());
        UploadResponse response = storageService.storeImage(file);

        assertTrue(response.getUrl().startsWith("/uploads/images/"));
        assertTrue(response.getUrl().endsWith(".png"));
        String filename = response.getUrl().substring(response.getUrl().lastIndexOf('/') + 1);
        Path saved = tempDir.resolve("images").resolve(filename);
        assertTrue(Files.exists(saved));
        assertEquals(pngBytes().length, Files.readAllBytes(saved).length);
    }

    @Test
    @DisplayName("应为 JPG / GIF / WEBP 识别正确扩展名，且忽略原始文件名")
    void shouldDetectSupportedImageFormats() {
        byte[] jpg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
        byte[] gif = "GIF89a012345".getBytes(StandardCharsets.US_ASCII);
        byte[] webp = new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};

        assertTrue(storageService.storeImage(new MockMultipartFile("file", "evil.exe", "image/jpeg", jpg)).getUrl().endsWith(".jpg"));
        assertTrue(storageService.storeImage(new MockMultipartFile("file", "a.txt", "image/gif", gif)).getUrl().endsWith(".gif"));
        assertTrue(storageService.storeImage(new MockMultipartFile("file", "b.bin", "image/webp", webp)).getUrl().endsWith(".webp"));
    }

    @Test
    @DisplayName("伪造 Content-Type 的非图片内容应被拒绝")
    void shouldRejectNonImageContent() {
        MockMultipartFile file = new MockMultipartFile("file", "fake.png", "image/png",
                "this is not an image".getBytes(StandardCharsets.UTF_8));
        BusinessException ex = assertThrows(BusinessException.class, () -> storageService.storeImage(file));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("仅支持"));
    }

    @Test
    @DisplayName("空文件应被拒绝")
    void shouldRejectEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);
        BusinessException ex = assertThrows(BusinessException.class, () -> storageService.storeImage(file));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("请选择要上传的图片"));
    }

    @Test
    @DisplayName("超过 5MB 的图片应被拒绝")
    void shouldRejectOversizedFile() {
        byte[] large = new byte[5 * 1024 * 1024 + 1];
        MockMultipartFile file = new MockMultipartFile("file", "large.png", "image/png", large);
        BusinessException ex = assertThrows(BusinessException.class, () -> storageService.storeImage(file));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("5MB"));
    }
}
