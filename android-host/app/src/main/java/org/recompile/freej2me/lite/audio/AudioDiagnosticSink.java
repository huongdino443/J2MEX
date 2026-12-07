package org.recompile.freej2me.lite.audio;

/** Routes audio diagnostics into the active runtime session log. */
public interface AudioDiagnosticSink {
    void record(String message);
}
