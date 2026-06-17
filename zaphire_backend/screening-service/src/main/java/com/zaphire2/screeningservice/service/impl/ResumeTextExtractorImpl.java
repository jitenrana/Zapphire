package com.zaphire2.screeningservice.service.impl;

import com.zaphire2.screeningservice.service.ResumeTextExtractor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Service;
import java.io.InputStream;

@Slf4j
@Service
public class ResumeTextExtractorImpl implements ResumeTextExtractor {

    private final Tika tika = new Tika();

    @Override
    public String extractText(InputStream inputStream) {
        try {
            AutoDetectParser parser = new AutoDetectParser();
            BodyContentHandler handler =
                    new BodyContentHandler(10 * 1024 * 1024); // 10MB
            Metadata metadata = new Metadata();

            parser.parse(inputStream, handler, metadata);
            String text = handler.toString();

            log.info("Text extracted successfully, length: {}",
                    text.length());
            return text.toLowerCase();

        } catch (Exception e) {
            log.error("Text extraction failed: {}", e.getMessage());
            return "";
        }
    }
}
