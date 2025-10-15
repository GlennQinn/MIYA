package fun.myia.pal.server.controller;

import fun.myia.pal.server.service.PdfToImageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/pdf")
public class PdfToImageController {

    @Autowired
    private PdfToImageService pdfToImageService;

    /**
     * 将PDF转换为单个长图片
     * @param pdfUrl PDF文件的URL
     * @return 转换后的图片URL
     */
    @PostMapping("/convert")
    public ResponseEntity<?> convertPdfToLongImage(@RequestParam("url") String pdfUrl) {
        try {
            String imageUrl = pdfToImageService.convertPdfToLongImage(pdfUrl);
            return ResponseEntity.ok(imageUrl);
        } catch (IOException e) {
            return ResponseEntity.badRequest().body("Failed to convert PDF: " + e.getMessage());
        }
    }
} 