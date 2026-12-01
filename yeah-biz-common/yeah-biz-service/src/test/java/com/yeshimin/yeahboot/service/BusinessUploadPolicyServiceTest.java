package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BusinessUploadPolicyServiceTest {

    private final BusinessUploadPolicyService service = new BusinessUploadPolicyService();

    @Test
    void acceptsPublicProductVideoWithinFiftyMegabytes() {
        MockMultipartFile file = this.file("video.mp4", "video/mp4", this.mp4Header());

        assertTrue(service.validate(file, BusinessUploadPolicyService.Channel.MCH, "MCH_PRODUCT_VIDEO"));
    }

    @Test
    void rejectsVideoContentPretendingToBePng() {
        MockMultipartFile file = this.file("cover.png", "image/png", this.mp4Header());

        assertThrows(BaseException.class, () -> service.validate(file,
                BusinessUploadPolicyService.Channel.MCH, "MCH_PRODUCT_VIDEO_COVER"));
    }

    @Test
    void enforcesAvatarSizeLimit() {
        byte[] content = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(this.pngHeader(), 0, content, 0, this.pngHeader().length);
        MockMultipartFile file = this.file("avatar.png", "image/png", content);

        assertThrows(BaseException.class, () -> service.validate(file,
                BusinessUploadPolicyService.Channel.APP, "APP_AVATAR"));
    }

    @Test
    void keepsAfterSaleImageUploadCompatibleAndPublic() {
        MockMultipartFile file = this.file("proof.jpg", "image/jpeg",
                new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 0});

        assertTrue(service.validate(file, BusinessUploadPolicyService.Channel.APP, "APP_AFTER_SALE"));
    }

    @Test
    void rejectsBusinessSceneFromOtherChannel() {
        MockMultipartFile file = this.file("avatar.png", "image/png", this.pngHeader());

        assertThrows(BaseException.class, () -> service.validate(file,
                BusinessUploadPolicyService.Channel.APP, "MCH_SHOP_LOGO"));
    }

    @Test
    void rejectsWrongTypeForProductVideoScene() {
        MockMultipartFile file = this.file("cover.png", "image/png", this.pngHeader());

        assertThrows(BaseException.class, () -> service.validate(file,
                BusinessUploadPolicyService.Channel.MCH, "MCH_PRODUCT_VIDEO"));
    }

    @Test
    void supportsExistingCallersWithoutSceneParameter() {
        MockMultipartFile file = this.file("chat-image.webp", "image/webp", this.webpHeader());

        assertDoesNotThrow(() -> service.validate(file, BusinessUploadPolicyService.Channel.APP, null));
    }

    @Test
    void validatesChatFileContentInsteadOfTrustingExtension() {
        MockMultipartFile fakePdf = this.file("chat.pdf", "application/pdf", "plain text".getBytes(StandardCharsets.UTF_8));
        MockMultipartFile validText = this.file("chat.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));
        MockMultipartFile binaryText = this.file("chat.txt", "text/plain", new byte[]{1, 0, 2});

        assertThrows(BaseException.class, () -> service.validate(fakePdf,
                BusinessUploadPolicyService.Channel.APP, "APP_CHAT_FILE"));
        assertDoesNotThrow(() -> service.validate(validText,
                BusinessUploadPolicyService.Channel.APP, "APP_CHAT_FILE"));
        assertThrows(BaseException.class, () -> service.validate(binaryText,
                BusinessUploadPolicyService.Channel.APP, "APP_CHAT_FILE"));
    }

    @Test
    void validatesOfficeArchiveStructure() throws IOException {
        MockMultipartFile valid = this.file("chat.docx", "application/octet-stream", this.officeArchive(true));
        MockMultipartFile invalid = this.file("chat.docx", "application/octet-stream", this.officeArchive(false));

        assertDoesNotThrow(() -> service.validate(valid, BusinessUploadPolicyService.Channel.MCH, "MCH_CHAT_FILE"));
        assertThrows(BaseException.class, () -> service.validate(invalid,
                BusinessUploadPolicyService.Channel.MCH, "MCH_CHAT_FILE"));
    }

    @Test
    void returnsPolicyVisibilityForFallbackVideo() {
        MockMultipartFile file = this.file("video.mp4", "video/mp4", this.mp4Header());

        assertEquals(true, service.validate(file, BusinessUploadPolicyService.Channel.MCH, null));
    }

    private MockMultipartFile file(String name, String contentType, byte[] content) {
        return new MockMultipartFile("file", name, contentType, content);
    }

    private byte[] pngHeader() {
        return new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    }

    private byte[] webpHeader() {
        return "RIFF0000WEBPVP8 ".getBytes(StandardCharsets.US_ASCII);
    }

    private byte[] mp4Header() {
        byte[] header = new byte[16];
        System.arraycopy("0000ftypisom".getBytes(StandardCharsets.US_ASCII), 0, header, 0, 12);
        return header;
    }

    private byte[] officeArchive(boolean valid) throws IOException {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(output)) {
            this.writeEntry(zip, "[Content_Types].xml", "<Types/>");
            this.writeEntry(zip, valid ? "word/document.xml" : "other/document.xml", "<document/>");
            zip.finish();
            return output.toByteArray();
        }
    }

    private void writeEntry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
