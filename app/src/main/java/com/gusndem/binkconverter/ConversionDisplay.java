package com.gusndem.binkconverter;

/** Main-thread presentation state. A completed conversion summary is independent of transient actions. */
final class ConversionDisplay {
    enum ExportKind {
        BIK("BIK"), PROFILE("profile CSV");
        final String label;
        ExportKind(String label) { this.label = label; }
    }

    private String summary = "";
    private String status = "Select an MP4 to begin.";

    String summary() { return summary; }
    String status() { return status; }

    void showStatus(String message) { status = message; }

    void inputSelected() {
        status = "MP4 selected. Set quality and FPS."
            + (summary.isEmpty() ? "" : "\nPrevious conversion remains available until you start a new conversion.");
    }

    void startConversion() {
        summary = "";
        status = "Preparing conversion…";
    }

    void finishConversion(String message, boolean completed, boolean withProfile) {
        summary = completed ? message : "";
        status = completed
            ? "Export BIK to save." + (withProfile ? "\nExport profile CSV to inspect compression." : "")
            : message;
    }

    void exportStarted(ExportKind kind) { status = "Exporting " + kind.label + "…"; }
    void exportComplete(ExportKind kind) { status = "Export complete: " + kind.label; }
    void exportCancelled(ExportKind kind) { status = "Export cancelled: " + kind.label; }
    void exportUnavailable(ExportKind kind) { status = "Export unavailable: " + kind.label; }
    void exportFailed(ExportKind kind, String reason) {
        status = "Export failed (" + kind.label + "); destination may be incomplete: " + reason;
    }
}
