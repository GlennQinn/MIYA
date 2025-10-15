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

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.*;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class PdfToImageService {
    private static final Logger logger = LoggerFactory.getLogger(PdfToImageService.class);
    private static final String IMAGE_FORMAT = "png";
    private static final float DEFAULT_DPI = 48; // 降低到48 DPI以减小图片大小
    private static final float SCALE_FACTOR = 0.5f; // 缩放到原始大小的一半
    private static final int BATCH_SIZE = 3; // 每批处理的页面数
    private static final int BUFFER_SIZE = 8192; // 8KB缓冲区

    @Autowired
    private OssController ossController;

    /**
     * 生成合并后的图片URL
     * @param originalUrl 原始PDF的URL
     * @return 合并后图片的URL
     */
    private String generateMergedImageUrl(String originalUrl) {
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
            
            // 如果文件名以.pdf结尾，替换为_merged.png
            if (filePath.toLowerCase().endsWith(".pdf")) {
                filePath = filePath.substring(0, filePath.length() - 4) + "_merged." + IMAGE_FORMAT;
            } else {
                // 如果没有.pdf后缀，直接添加_merged.png
                filePath = filePath + "_merged." + IMAGE_FORMAT;
            }
            
            return filePath;
            
        } catch (Exception e) {
            logger.error("Failed to generate merged image URL: {}", originalUrl, e);
            throw new IllegalArgumentException("Invalid URL: " + e.getMessage());
        }
    }

    /**
     * 计算合适的DPI值
     */
    private float calculateOptimalDPI(PDPage page) {
        float pageWidthPt = page.getMediaBox().getWidth();
        float pageHeightPt = page.getMediaBox().getHeight();

        // 计算原始DPI下的像素尺寸
        float widthPx = pageWidthPt * DEFAULT_DPI / 72f * SCALE_FACTOR;
        float heightPx = pageHeightPt * DEFAULT_DPI / 72f * SCALE_FACTOR;

        logger.info("PDF页面尺寸 - 宽度: {}px, 高度: {}px", widthPx, heightPx);
        
        return DEFAULT_DPI * SCALE_FACTOR;
    }

    /**
     * 将PDF转换为单个长图片并上传到OSS
     */
    public String convertPdfToLongImage(String pdfUrl) throws IOException {
        String targetImageUrl = generateMergedImageUrl(pdfUrl);
        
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
            PDFRenderer pdfRenderer = new PDFRenderer(document);
            pdfRenderer.setSubsamplingAllowed(true); // 启用子采样以减少内存使用

            // 计算总高度和最大宽度
            int totalHeight = 0;
            int maxWidth = 0;
            float[] dpiValues = new float[pageCount];

            // 第一次遍历：计算尺寸
            for (int i = 0; i < pageCount; i++) {
                PDPage page = document.getPage(i);
                float dpi = calculateOptimalDPI(page);
                dpiValues[i] = dpi;

                float widthPt = page.getMediaBox().getWidth();
                float heightPt = page.getMediaBox().getHeight();
                int width = Math.round(widthPt * dpi / 72f);
                int height = Math.round(heightPt * dpi / 72f);

                totalHeight += height;
                maxWidth = Math.max(maxWidth, width);
            }

            logger.info("合并后图片尺寸 - 宽度: {}px, 总高度: {}px", maxWidth, totalHeight);

            // 创建合并后的图片，使用TYPE_3BYTE_BGR类型以减少内存使用
            BufferedImage mergedImage = new BufferedImage(maxWidth, totalHeight, BufferedImage.TYPE_3BYTE_BGR);
            Graphics2D g2d = mergedImage.createGraphics();
            g2d.setColor(Color.WHITE);
            g2d.fillRect(0, 0, maxWidth, totalHeight);

            // 设置渲染质量
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

            // 分批处理页面
            int currentHeight = 0;
            for (int i = 0; i < pageCount; i++) {
                BufferedImage image = pdfRenderer.renderImageWithDPI(i, dpiValues[i]);
                g2d.drawImage(image, 0, currentHeight, null);
                currentHeight += image.getHeight();
                image.flush(); // 立即释放内存
                
                // 每处理BATCH_SIZE页，执行一次GC
                if ((i + 1) % BATCH_SIZE == 0) {
                    System.gc(); // 建议JVM执行垃圾回收
                }
            }
            g2d.dispose();

            // 使用带缓冲的输出流
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            BufferedOutputStream bufferedOutput = new BufferedOutputStream(outputStream, BUFFER_SIZE);
            
            // 使用ImageWriter设置压缩参数
            ImageWriter writer = ImageIO.getImageWritersByFormatName(IMAGE_FORMAT).next();
            ImageWriteParam writeParam = writer.getDefaultWriteParam();
            if (writeParam.canWriteCompressed()) {
                writeParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                writeParam.setCompressionQuality(0.5f);
            }
            
            ImageOutputStream imageOutputStream = ImageIO.createImageOutputStream(bufferedOutput);
            writer.setOutput(imageOutputStream);
            writer.write(null, new IIOImage(mergedImage, null, null), writeParam);
            writer.dispose();
            imageOutputStream.close();
            bufferedOutput.close();
            
            // 上传到OSS
            byte[] imageData = outputStream.toByteArray();
            String ossUrl = ossController.uploadBytes(imageData, targetImageUrl);
            logger.info("Generated and uploaded merged image to OSS: {}", ossUrl);
            
            // 清理资源
            mergedImage.flush();
            System.gc();
            
            return ossUrl;
        }
    }
} 