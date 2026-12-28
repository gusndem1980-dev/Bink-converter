package com.gusndem.binkconverter;

public class ConversionDisplayTest {
    private static void eq(String expected, String actual) {
        if (!expected.equals(actual)) throw new AssertionError("Expected: " + expected + "; actual: " + actual);
    }
    public static void main(String[] args) {
        ConversionDisplay d = new ConversionDisplay();
        String original = "Conversion complete: 75.22 MB | Video 39979 kbps | 60 fps\nTarget: 75.00 MB | Deviation: +0.3%\nTime: 3:26 | Passes: 1/2";
        eq("", d.summary());
        d.inputSelected();
        eq("", d.summary());
        d.startConversion();
        d.showStatus("Decoding video…");
        d.finishConversion(original, true, true);
        eq(original, d.summary());
        eq("Export BIK to save.\nExport profile CSV to inspect compression.", d.status());
        for (ConversionDisplay.ExportKind kind : ConversionDisplay.ExportKind.values()) {
            d.exportStarted(kind); eq(original, d.summary());
            d.exportComplete(kind); eq(original, d.summary());
            eq("Export complete: " + kind.label, d.status());
            d.exportCancelled(kind); eq(original, d.summary());
            eq("Export cancelled: " + kind.label, d.status());
            d.exportFailed(kind, "disk full"); eq(original, d.summary());
            eq("Export failed (" + kind.label + "); destination may be incomplete: disk full", d.status());
            d.exportUnavailable(kind); eq(original, d.summary());
        }
        d.showStatus("Invalid target"); eq(original, d.summary());
        d.startConversion(); eq("", d.summary());
        d.finishConversion("Conversion cancelled", false, true);
        eq("", d.summary()); eq("Conversion cancelled", d.status());
        d.startConversion();
        d.finishConversion("Conversion failed: decoder", false, true);
        eq("", d.summary()); eq("Conversion failed: decoder", d.status());
        d.startConversion(); d.finishConversion("Second result", true, false);
        eq("Second result", d.summary()); eq("Export BIK to save.", d.status());
        d.inputSelected(); eq("Second result", d.summary());
        eq("MP4 selected. Set quality and FPS.\nPrevious conversion remains available until you start a new conversion.", d.status());
        d.startConversion(); eq("", d.summary());
        System.out.println("PASS: conversion summary and export-status independence");
    }
}
