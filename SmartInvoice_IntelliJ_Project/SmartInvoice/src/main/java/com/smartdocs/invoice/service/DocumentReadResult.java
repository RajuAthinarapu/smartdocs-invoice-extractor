package com.smartdocs.invoice.service;

/** Result returned by the local document reader: extracted text and saved source path. */
public record DocumentReadResult(String text, String savedFilePath) {
}
