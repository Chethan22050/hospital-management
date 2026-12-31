package com.medicare.model.interfaces;

import com.medicare.exception.MedicareException;
import java.io.File;

/**
 * Contract for objects or services that can export structured content to disk.
 */
public interface Exportable {
    File exportToFile(File destination) throws MedicareException;
    String formatExportContent();
}
