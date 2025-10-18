package com.resma.renamepic;

import java.io.File;

public class PhotoItem {
    private File file;
    private int originalNumber;
    private final String baseName;
    private boolean placeholder = false;

    // Constructores
    public PhotoItem(File file, int originalNumber, String baseName) {
        this.file = file;
        this.originalNumber = originalNumber;
        this.baseName = baseName;
    }

    public PhotoItem(boolean placeholder) {
        this.file = null;
        this.originalNumber = -2;
        this.baseName = "";
        this.placeholder = placeholder;
    }

    public File getFile() { return file; }
    public void setFile(File file) { this.file = file; }
    public int getOriginalNumber() { return originalNumber; }
    public void setOriginalNumber(int originalNumber) { this.originalNumber = originalNumber; }
    public String getBaseName() { return baseName; }
    public boolean isPlaceholder() { return placeholder; }
    public boolean isUnnumbered() { return originalNumber == -1; }
}
