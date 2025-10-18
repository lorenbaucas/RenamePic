package com.resma.renamepic;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.TilePane;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.prefs.Preferences;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RenamePicController {

    @FXML private ScrollPane scrollPane;
    @FXML private TilePane photoTilePane;
    @FXML private FlowPane folderListPane;

    private File currentFolder = null;
    private final ObservableList<PhotoItem> observableItems = FXCollections.observableArrayList();

    // drag & drop
    private AnimationTimer scrollTimer = null;
    private boolean shouldScrollUp = false;
    private boolean shouldScrollDown = false;
    private static final double EDGE_THRESHOLD = 40.0;
    private static final double MAX_SCROLL_DELTA = 0.02;
    private static final int COLUMNS = 3;
    private PhotoItem draggingItem = null;
    private PhotoItem placeholder = null;
    private int placeholderIndex = -1;

    // Carpeta guardadas y persistencia
    private final List<String> savedFolders = new ArrayList<>();
    private static final String PREF_KEY_COUNT = "folders.count";
    private static final String PREF_KEY_PREFIX = "folders.path.";
    private static final String PREF_KEY_LAST_OPENED = "folders.lastOpened";
    private final Preferences prefs = Preferences.userNodeForPackage(RenamePicController.class);

    @FXML
    public void initialize() {
        photoTilePane.setPadding(new Insets(10));
        photoTilePane.setHgap(12);
        photoTilePane.setVgap(12);
        photoTilePane.setPrefColumns(COLUMNS);
        scrollPane.setContent(photoTilePane);

        loadSavedFoldersFromPrefs();
        refreshFolderChips();

        Platform.runLater(() -> {
            String last = prefs.get(PREF_KEY_LAST_OPENED, null);
            File start = null;
            if (last != null) {
                File f = new File(last);
                if (f.exists() && f.isDirectory()) start = f;
            }
            if (start == null && !savedFolders.isEmpty()) {
                // buscar la última carpeta válida en savedFolders (desde final)
                for (int i = savedFolders.size() - 1; i >= 0; i--) {
                    File f = new File(savedFolders.get(i));
                    if (f.exists() && f.isDirectory()) {
                        start = f;
                        break;
                    }
                }
            }
            if (start != null) {
                openFolder(start, /*saveLastOpened*/ false);
            }
        });

        setupDragAndDrop();
    }

    @FXML
    private void handleAddFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Select Image Folder to Add");
        File folder = chooser.showDialog(new Stage());
        if (folder == null) return;
        if (!folder.isDirectory()) return;

        String path = folder.getAbsolutePath();
        if (savedFolders.contains(path)) {
            showAlert("Folder already added.", Alert.AlertType.INFORMATION);
            // seleccionar esa carpeta y abrirla
            openFolder(folder, true);
            return;
        }

        savedFolders.add(path);
        sortSavedFolders();
        saveSavedFoldersToPrefs();
        refreshFolderChips();

        openFolder(folder, true);
    }

    private void refreshFolderChips() {
        folderListPane.getChildren().clear();

        for (String path : new ArrayList<>(savedFolders)) {
            File f = new File(path);
            String displayName = f.getName().isEmpty() ? path : f.getName();

            Label nameLabel = new Label(displayName);
            nameLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #222;");
            nameLabel.setMaxWidth(220);
            nameLabel.setEllipsisString("...");
            nameLabel.setTooltip(new Tooltip(path));
            nameLabel.setOnMouseClicked(e -> {
                File folder = new File(path);
                if (folder.exists() && folder.isDirectory()) {
                    openFolder(folder, true);
                    refreshFolderChips();
                } else {
                    showAlert("Folder not found: " + path, Alert.AlertType.ERROR);
                }
            });

            Button closeBtn = getButton(path, displayName);

            boolean isActive = currentFolder != null && currentFolder.getAbsolutePath().equals(path);
            String borderColor = isActive ? "#33aa55" : "#e6e6e6";
            String backgroundColor = isActive ? "#eaf8ee" : "#ffffff";

            String chipStyle = String.format(
                    "-fx-background-color: %s; " +
                            "-fx-border-color: %s; " +
                            "-fx-border-width: 2; " +
                            "-fx-border-radius: 8; " +
                            "-fx-background-radius: 8; " +
                            "-fx-padding: 6 8 6 10; " +
                            "-fx-effect: dropshadow(two-pass-box, rgba(0,0,0,0.03), 4, 0, 0, 1);",
                    backgroundColor, borderColor
            );

            HBox chipBox = new HBox(6);
            chipBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            chipBox.setStyle(chipStyle);

            chipBox.getChildren().addAll(nameLabel, closeBtn);
            FlowPane.setMargin(chipBox, new Insets(0, 6, 0, 0));
            folderListPane.getChildren().add(chipBox);
        }
    }

    private Button getButton(String path, String displayName) {
        Button closeBtn = new Button("✕");
        closeBtn.setFocusTraversable(false);
        closeBtn.setPrefSize(20, 20);
        closeBtn.setMinSize(20, 20);
        closeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #9b1c1c; -fx-font-weight: bold; -fx-padding: 0;");
        closeBtn.setOnMouseEntered(ev -> closeBtn.setStyle(
                "-fx-background-color: rgba(155,28,28,0.08); -fx-text-fill: #c92b2b; -fx-font-weight:bold; -fx-padding:0; -fx-background-radius:4;"
        ));
        closeBtn.setOnMouseExited(ev -> closeBtn.setStyle(
                "-fx-background-color: transparent; -fx-text-fill: #9b1c1c; -fx-font-weight:bold; -fx-padding:0;"
        ));
        closeBtn.setTooltip(new Tooltip("Remove"));
        closeBtn.setOnAction(e -> {
            Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Remove saved folder '" + displayName + "'?", ButtonType.YES, ButtonType.NO);
            a.setTitle("Confirm");
            a.setHeaderText(null);
            Optional<ButtonType> res = a.showAndWait();
            if (res.isPresent() && res.get() == ButtonType.YES) {
                savedFolders.remove(path);
                saveSavedFoldersToPrefs();
                refreshFolderChips();

                if (currentFolder != null && currentFolder.getAbsolutePath().equals(path)) {
                    if (!savedFolders.isEmpty()) {
                        File fallback = new File(savedFolders.getLast());
                        if (fallback.exists() && fallback.isDirectory()) openFolder(fallback, true);
                    } else {
                        currentFolder = null;
                        observableItems.clear();
                        refreshTiles();
                        prefs.remove(PREF_KEY_LAST_OPENED);
                    }
                }
            }
        });
        return closeBtn;
    }

    private void sortSavedFolders() {
        savedFolders.sort(Comparator.comparing(s -> new File(s).getName().toLowerCase()));
    }

    private void saveSavedFoldersToPrefs() {
        try {
            prefs.putInt(PREF_KEY_COUNT, savedFolders.size());
            for (int i = 0; i < savedFolders.size(); i++) {
                prefs.put(PREF_KEY_PREFIX + i, savedFolders.get(i));
            }
            int stored = prefs.getInt(PREF_KEY_COUNT, 0);
            for (int i = savedFolders.size(); i < stored; i++) {
                prefs.remove(PREF_KEY_PREFIX + i);
            }
            prefs.putInt(PREF_KEY_COUNT, savedFolders.size());
            prefs.flush();
        } catch (Exception ex) {
            showAlert("Failed to save folders: " + ex.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void loadSavedFoldersFromPrefs() {
        savedFolders.clear();
        int count = prefs.getInt(PREF_KEY_COUNT, 0);
        for (int i = 0; i < count; i++) {
            String p = prefs.get(PREF_KEY_PREFIX + i, null);
            if (p != null) savedFolders.add(p);
        }
        sortSavedFolders();
    }

    private void setLastOpenedFolder(File folder) {
        if (folder == null) {
            prefs.remove(PREF_KEY_LAST_OPENED);
            return;
        }
        prefs.put(PREF_KEY_LAST_OPENED, folder.getAbsolutePath());
        try { prefs.flush(); } catch (Exception ignored) {}
    }

    private void openFolder(File folder, boolean saveAsLastOpened) {
        if (folder == null) return;
        if (!folder.exists() || !folder.isDirectory()) {
            showAlert("Not a folder: " + folder, Alert.AlertType.ERROR);
            return;
        }

        currentFolder = folder;
        loadImagesFromFolder(folder);
        refreshTiles();

        String path = folder.getAbsolutePath();
        if (!savedFolders.contains(path)) {
            savedFolders.add(path);
            sortSavedFolders();
            saveSavedFoldersToPrefs();
        }

        if (saveAsLastOpened) setLastOpenedFolder(folder);

        refreshFolderChips();
    }

    @FXML
    private void handleSave() {
        if (currentFolder == null || observableItems.isEmpty()) {
            showAlert("No folder selected or no images to rename.", Alert.AlertType.INFORMATION);
            return;
        }

        List<PhotoItem> items = new ArrayList<>(observableItems);
        int newNumberCounter = 1;
        for (PhotoItem item : items) {
            if (item.isPlaceholder()) continue;

            String newBaseName = item.getBaseName();
            String extension = getFileExtension(item.getFile());
            String newName = newNumberCounter + "_" + newBaseName + (extension.isEmpty() ? "" : "." + extension);
            File newFile = new File(currentFolder, newName);

            if (!item.getFile().getName().equals(newName)) {
                if (!item.getFile().renameTo(newFile)) {
                    showAlert("Failed to rename: " + item.getFile().getName(), Alert.AlertType.ERROR);
                    return;
                }
                item.setFile(newFile);
            }
            item.setOriginalNumber(newNumberCounter);
            newNumberCounter++;
        }

        showAlert("Renaming completed!", Alert.AlertType.INFORMATION);
        loadImagesFromFolder(currentFolder);
        refreshTiles();
    }

    private void loadImagesFromFolder(File folder) {
        observableItems.clear();

        File[] files = folder.listFiles();
        if (files == null) return;

        List<File> imageFiles = new ArrayList<>();
        for (File file : files) {
            if (file.isFile() && isImageFile(file)) imageFiles.add(file);
        }

        Pattern pattern = Pattern.compile("^(\\d+)_(.+)$");
        List<PhotoItem> numbered = new ArrayList<>();
        List<PhotoItem> unnumbered = new ArrayList<>();

        for (File file : imageFiles) {
            String baseName = getBaseName(file.getName());
            Matcher m = pattern.matcher(baseName);
            if (m.matches()) {
                try {
                    int number = Integer.parseInt(m.group(1));
                    String namePart = m.group(2);
                    numbered.add(new PhotoItem(file, number, namePart));
                } catch (NumberFormatException e) {
                    unnumbered.add(new PhotoItem(file, -1, baseName));
                }
            } else {
                unnumbered.add(new PhotoItem(file, -1, baseName));
            }
        }

        numbered.sort(Comparator.comparingInt(PhotoItem::getOriginalNumber));
        unnumbered.sort(Comparator.comparing(PhotoItem::getBaseName));

        observableItems.addAll(numbered);
        observableItems.addAll(unnumbered);
    }

    private boolean isImageFile(File file) {
        String name = file.getName().toLowerCase();
        return name.matches(".*\\.(jpg|jpeg|png|gif|bmp)$");
    }

    private String getBaseName(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        return dotIndex == -1 ? fileName : fileName.substring(0, dotIndex);
    }

    private String getFileExtension(File file) {
        String name = file.getName();
        int dotIndex = name.lastIndexOf('.');
        return dotIndex == -1 ? "" : name.substring(dotIndex + 1);
    }

    private void setupDragAndDrop() {
        photoTilePane.setOnDragOver(ev -> {
            // Autoscroll
            if (scrollPane != null) {
                Point2D spLocal = scrollPane.sceneToLocal(ev.getSceneX(), ev.getSceneY());
                double spY = spLocal.getY();
                double viewportH = scrollPane.getViewportBounds().getHeight();
                shouldScrollUp = spY >= 0 && spY < EDGE_THRESHOLD;
                shouldScrollDown = spY >= 0 && spY > viewportH - EDGE_THRESHOLD;
            }

            Point2D cursorInTilePane = new Point2D(ev.getX(), ev.getY());
            int targetIndex = findInsertionIndex(cursorInTilePane);

            if (placeholder == null) {
                placeholder = new PhotoItem(true);
                observableItems.add(Math.min(targetIndex, observableItems.size()), placeholder);
                refreshTiles();
            } else {
                int currentIndex = observableItems.indexOf(placeholder);
                if (currentIndex == -1) {
                    observableItems.add(Math.min(targetIndex, observableItems.size()), placeholder);
                    refreshTiles();
                } else if (currentIndex != targetIndex) {
                    observableItems.remove(placeholder);
                    observableItems.add(Math.min(targetIndex, observableItems.size()), placeholder);
                    refreshTiles();
                }
            }

            ev.acceptTransferModes(TransferMode.MOVE);
            ev.consume();
        });

        photoTilePane.setOnDragExited(ev -> {
            shouldScrollUp = false;
            shouldScrollDown = false;
            ev.consume();
        });

        photoTilePane.setOnDragDropped(ev -> {
            Dragboard db = ev.getDragboard();
            boolean success = false;

            if (db.hasString() && draggingItem != null) {
                int insertIndex = observableItems.indexOf(placeholder);
                if (insertIndex == -1) insertIndex = observableItems.size();

                if (placeholder != null) observableItems.remove(placeholder);

                observableItems.add(Math.min(insertIndex, observableItems.size()), draggingItem);
                success = true;
            }

            draggingItem = null;
            placeholder = null;
            placeholderIndex = -1;
            refreshTiles();

            if (scrollTimer != null) scrollTimer.stop();
            ev.setDropCompleted(success);
            ev.consume();
        });

        // Timer de scroll automático
        scrollTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (scrollPane == null) return;
                double v = scrollPane.getVvalue();
                double delta = 0.0;
                if (shouldScrollUp) delta = -MAX_SCROLL_DELTA;
                else if (shouldScrollDown) delta = MAX_SCROLL_DELTA;
                double target = Math.max(0, Math.min(1, v + delta));
                scrollPane.setVvalue(v + (target - v) * 0.25);
            }
        };
    }

    /**
     * Encuentra el índice óptimo para insertar el placeholder,
     * basado en qué celda está más cerca del cursor (en distancia euclidiana).
     * Si el cursor está más abajo que todos los ítems, devuelve el tamaño de la lista.
     */
    private int findInsertionIndex(Point2D cursor) {
        List<Node> children = photoTilePane.getChildren();
        if (children.isEmpty()) return 0;

        double minDistance = Double.MAX_VALUE;
        int bestIndex = 0;
        boolean cursorBelowAll = true;

        for (int i = 0; i < children.size(); i++) {
            Node node = children.get(i);
            Bounds bounds = node.getBoundsInParent();

            // Verificar si el cursor está dentro del área del nodo (con margen vertical)
            double centerY = bounds.getMinY() + bounds.getHeight() / 2.0;
            if (cursor.getY() <= centerY + bounds.getHeight() / 2.0) {
                cursorBelowAll = false;
            }

            // Calcular distancia desde el cursor al centro del nodo
            double nodeCenterX = bounds.getMinX() + bounds.getWidth() / 2.0;
            double nodeCenterY = bounds.getMinY() + bounds.getHeight() / 2.0;
            double dx = cursor.getX() - nodeCenterX;
            double dy = cursor.getY() - nodeCenterY;
            double distance = Math.sqrt(dx * dx + dy * dy);

            if (distance < minDistance) {
                minDistance = distance;
                bestIndex = i;
            }
        }

        if (cursorBelowAll) return observableItems.size();

        // Decidir si insertar ANTES o DESPUÉS del nodo más cercano
        Node bestNode = children.get(bestIndex);
        Bounds bestBounds = bestNode.getBoundsInParent();
        double bestCenterY = bestBounds.getMinY() + bestBounds.getHeight() / 2.0;

        if (cursor.getY() < bestCenterY) return bestIndex;
        else return bestIndex + 1;
    }

    private void refreshTiles() {
        photoTilePane.getChildren().clear();

        for (int i = 0; i < observableItems.size(); i++) {
            PhotoItem item = observableItems.get(i);

            if (item.isPlaceholder()) {
                PhotoListCell ph = new PhotoListCell();
                ph.update(item, i, false, false);
                makeTileDragHandlers(ph, item);
                photoTilePane.getChildren().add(ph);
                continue;
            }

            boolean unnumbered = item.isUnnumbered();
            boolean changed;
            int visualNumber = i + 1;
            if (item.getOriginalNumber() == -1) changed = true;
            else changed = (item.getOriginalNumber() != visualNumber);

            PhotoListCell tile = new PhotoListCell();
            tile.update(item, i, changed, unnumbered);
            makeTileDragHandlers(tile, item);
            photoTilePane.getChildren().add(tile);
        }
    }

    private void makeTileDragHandlers(Node tileNode, PhotoItem item) {
        tileNode.setOnDragDetected(me -> {
            if (item.isPlaceholder()) return;

            draggingItem = item;

            Dragboard db = tileNode.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString("drag");
            db.setContent(content);

            int fromIndex = observableItems.indexOf(draggingItem);
            if (fromIndex != -1) {
                placeholder = new PhotoItem(true);
                observableItems.remove(fromIndex);
                observableItems.add(Math.min(fromIndex, observableItems.size()), placeholder);
                placeholderIndex = fromIndex;
            }

            refreshTiles();
            if (scrollTimer != null) scrollTimer.start();
            me.consume();
        });

        tileNode.setOnDragDone(me -> {
            if (scrollTimer != null) scrollTimer.stop();
            shouldScrollUp = false;
            shouldScrollDown = false;

            if (placeholder != null) {
                observableItems.remove(placeholder);
                placeholder = null;
            }
            draggingItem = null;
            placeholderIndex = -1;
            refreshTiles();
            me.consume();
        });
    }

    private void showAlert(String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle("RenamePic");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
