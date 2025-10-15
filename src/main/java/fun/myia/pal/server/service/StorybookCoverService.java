package fun.myia.pal.server.service;

import fun.myia.pal.server.controller.OssController;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

@Service
public class StorybookCoverService {
    
    private static final Logger logger = LoggerFactory.getLogger(StorybookCoverService.class);
    private static final String IMAGE_FORMAT = "png";
    private static final float COVER_DPI = 150; // 封面使用较高DPI保证质量
    private static final int BUFFER_SIZE = 8192; // 8KB缓冲区

    @Autowired
    private OssController ossController;

    /**
     * 生成封面图片URL
     * @param originalUrl 原始PDF的URL
     * @return 封面图片的URL
     */
    private String generateCoverImageUrl(String originalUrl) {
        try {
            // 解码URL
            String decodedUrl = URLDecoder.decode(originalUrl, StandardCharsets.UTF_8.name());
            
            // 移除查询参数（如果有）
            String urlWithoutQuery = decodedUrl.split("\\?")[0];
            
            // 提取实际的文件路径
            String filePath;
            if (urlWithoutQuery.contains("/storybook/")) {
                // 提取/storybook/及其后面的路径部分
                filePath = urlWithoutQuery.substring(urlWithoutQuery.indexOf("/storybook/"));
                // 移除开头的斜杠
                filePath = filePath.startsWith("/") ? filePath.substring(1) : filePath;
            } else {
                // 如果不包含/storybook/，则从最后一个/开始提取
                int lastSlashIndex = urlWithoutQuery.lastIndexOf("/");
                filePath = lastSlashIndex >= 0 ? urlWithoutQuery.substring(lastSlashIndex + 1) : urlWithoutQuery;
            }
            
            // 如果文件名以.pdf结尾，替换为_cover.png
            if (filePath.toLowerCase().endsWith(".pdf")) {
                filePath = filePath.substring(0, filePath.length() - 4) + "_cover.png";
            } else {
                filePath = filePath + "_cover.png";
            }
            
            return filePath;
        } catch (Exception e) {
            logger.error("生成封面URL失败: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 从PDF第一页生成封面图片并上传到OSS
     * @param pdfUrl PDF文件的URL
     * @return 封面图片的URL，失败返回null
     */
    public String generateCoverFromPdf(String pdfUrl) {
        if (pdfUrl == null || pdfUrl.trim().isEmpty()) {
            logger.warn("PDF URL为空，无法生成封面");
            return null;
        }

        String targetImageUrl = generateCoverImageUrl(pdfUrl);
        if (targetImageUrl == null) {
            logger.error("无法生成封面图片URL");
            return null;
        }

        try {
            // 使用带缓冲的流读取PDF
            byte[] pdfBytes;
            try (BufferedInputStream bufferedInput = new BufferedInputStream(
                    new URL(pdfUrl).openStream(), BUFFER_SIZE)) {
                ByteArrayOutputStream byteOutput = new ByteArrayOutputStream();
                byte[] buffer = new byte[BUFFER_SIZE];
                int bytesRead;
                while ((bytesRead = bufferedInput.read(buffer)) != -1) {
                    byteOutput.write(buffer, 0, bytesRead);
                }
                pdfBytes = byteOutput.toByteArray();
            }

            // 使用byte数组加载PDF
            try (PDDocument document = Loader.loadPDF(pdfBytes)) {
                int pageCount = document.getNumberOfPages();
                if (pageCount == 0) {
                    logger.warn("PDF文件没有页面，无法生成封面");
                    return null;
                }

                // 只处理第一页
                PDPage firstPage = document.getPage(0);
                PDFRenderer pdfRenderer = new PDFRenderer(document);
                pdfRenderer.setSubsamplingAllowed(true); // 启用子采样以减少内存使用

                // 计算第一页的尺寸
                float widthPt = firstPage.getMediaBox().getWidth();
                float heightPt = firstPage.getMediaBox().getHeight();
                int width = Math.round(widthPt * COVER_DPI / 72f);
                int height = Math.round(heightPt * COVER_DPI / 72f);

                logger.info("封面图片尺寸 - 宽度: {}px, 高度: {}px", width, height);

                // 渲染第一页为图片
                BufferedImage coverImage = pdfRenderer.renderImageWithDPI(0, COVER_DPI);
                
                // 如果图片尺寸过大，进行缩放
                if (width > 800 || height > 1000) {
                    double scale = Math.min(800.0 / width, 1000.0 / height);
                    int newWidth = (int) (width * scale);
                    int newHeight = (int) (height * scale);
                    
                    BufferedImage scaledImage = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
                    Graphics2D g2d = scaledImage.createGraphics();
                    g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    
                    g2d.drawImage(coverImage, 0, 0, newWidth, newHeight, null);
                    g2d.dispose();
                    coverImage = scaledImage;
                    
                    logger.info("封面图片已缩放 - 新尺寸: {}x{}px", newWidth, newHeight);
                }

                // 将图片转换为字节数组
                ByteArrayOutputStream imageOutputStream = new ByteArrayOutputStream();
                ImageIO.write(coverImage, IMAGE_FORMAT, imageOutputStream);
                byte[] imageBytes = imageOutputStream.toByteArray();

                // 上传到OSS
                String uploadedUrl = ossController.uploadBytes(imageBytes, targetImageUrl);
                if (uploadedUrl != null) {
                    logger.info("封面图片上传成功: {}", uploadedUrl);
                    return uploadedUrl;
                } else {
                    logger.error("封面图片上传失败");
                    return null;
                }
            }
        } catch (Exception e) {
            logger.error("生成封面失败: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 检查PDF文件是否有效
     * @param pdfUrl PDF文件的URL
     * @return 是否有效
     */
    public boolean isValidPdf(String pdfUrl) {
        if (pdfUrl == null || pdfUrl.trim().isEmpty()) {
            return false;
        }

        try {
            // 使用带缓冲的流读取PDF
            byte[] pdfBytes;
            try (BufferedInputStream bufferedInput = new BufferedInputStream(
                    new URL(pdfUrl).openStream(), BUFFER_SIZE)) {
                ByteArrayOutputStream byteOutput = new ByteArrayOutputStream();
                byte[] buffer = new byte[BUFFER_SIZE];
                int bytesRead;
                while ((bytesRead = bufferedInput.read(buffer)) != -1) {
                    byteOutput.write(buffer, 0, bytesRead);
                }
                pdfBytes = byteOutput.toByteArray();
            }

            // 尝试加载PDF
            try (PDDocument document = Loader.loadPDF(pdfBytes)) {
                return document.getNumberOfPages() > 0;
            }
        } catch (Exception e) {
            logger.warn("PDF文件无效: {}", e.getMessage());
            return false;
        }
    }
}
