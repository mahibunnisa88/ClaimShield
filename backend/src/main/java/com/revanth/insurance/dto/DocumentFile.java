package com.revanth.insurance.dto;

public record DocumentFile(String fileName, String contentType, byte[] content) {
}
