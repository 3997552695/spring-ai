package com.hqyj.tool;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class WordTools {

    private final String outputDir = "C:/test/word";
    private final String baseUrl = "http://localhost:8080";
    private static final DateTimeFormatter FILE_TIME =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Tool(
        name = "word_tool",
        description = "根据内容生成一个 Word 文档并保存，返回可下载的链接。"
    )
    public String wordTool(
        @ToolParam(description = "文档内容")
        String content) {
        try {
            String fileName = LocalDateTime.now().format(FILE_TIME) + ".docx";

            Path dir = Path.of(outputDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(fileName);

            try (XWPFDocument doc = new XWPFDocument();
                 FileOutputStream out = new FileOutputStream(target.toFile())) {

                // 只写正文内容
                XWPFRun run = doc.createParagraph().createRun();
                run.setText(content == null ? "" : content);
                run.setFontSize(11);

                doc.write(out);
            }

            String downloadUrl = baseUrl + "/upload/" + fileName;
            return "写入成功，下载链接：<a href=\"" + downloadUrl + "\">点击下载</a>";
        } catch (Exception e) {
            return "出现异常：" + e.getMessage();
        }
    }
}