package com.zaphire2.screeningservice.service;

import java.io.InputStream;

public interface ResumeTextExtractor {
    String extractText(InputStream inputStream);
}