package com.resma.renamepic;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PhotoListCell extends StackPane {
    private static final Map<String, Image> THUMB_CACHE = new ConcurrentHashMap<>();

    public static final double TILE_WIDTH = 220;
    public static final double TILE_HEIGHT = 200;
    public static final double THUMB_SIZE = 120;

    private final ImageView imageView = new ImageView();
    private final Label numberLabel = new Label();
    private final Label nameLabel = new Label();

    public PhotoListCell() {
        setPrefSize(TILE_WIDTH, TILE_HEIGHT);
        setMinSize(TILE_WIDTH, TILE_HEIGHT);
        setMaxSize(TILE_WIDTH, TILE_HEIGHT);

        imageView.setFitWidth(THUMB_SIZE);
        imageView.setFitHeight(THUMB_SIZE);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);

        numberLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        nameLabel.setStyle("-fx-font-size: 14px;");
        nameLabel.setWrapText(true);
        nameLabel.setMaxWidth(TILE_WIDTH - 20);

        VBox contentBox = new VBox(8);
        contentBox.setAlignment(Pos.TOP_CENTER);
        contentBox.setPadding(new Insets(8));
        contentBox.getChildren().addAll(imageView, numberLabel, nameLabel);

        setAlignment(contentBox, Pos.CENTER);
        getChildren().add(contentBox);

        setStyle("-fx-background-color: white; -fx-background-radius:6;");
        setCursor(Cursor.HAND);
    }

    public void update(PhotoItem item, int visualIndex, boolean changed, boolean unnumbered) {
        if (item == null || item.isPlaceholder()) {
            imageView.setImage(null);
            numberLabel.setText("");
            nameLabel.setText("(drop here)");
            setBorder(new Border(new BorderStroke(Color.web("#888"),
                    BorderStrokeStyle.DASHED, new CornerRadii(6), new BorderWidths(2))));
            return;
        }

        // thumbnail
        Image thumb = loadThumb(item.getFile());
        imageView.setImage(thumb);

        // Mostrar siempre número visual
        numberLabel.setText(String.valueOf(visualIndex + 1));
        nameLabel.setText(item.getBaseName());

        if (unnumbered) {
            setBorder(new Border(new BorderStroke(Color.web("#f0b400"),
                    BorderStrokeStyle.SOLID, new CornerRadii(6), new BorderWidths(3))));
        } else if (changed) {
            setBorder(new Border(new BorderStroke(Color.web("#35b36b"),
                    BorderStrokeStyle.SOLID, new CornerRadii(6), new BorderWidths(3))));
        } else {
            setBorder(new Border(new BorderStroke(Color.TRANSPARENT,
                    BorderStrokeStyle.NONE, CornerRadii.EMPTY, BorderWidths.DEFAULT)));
        }
    }

    private Image loadThumb(File file) {
        if (file == null) return null;
        String key = file.getAbsolutePath();
        Image img = THUMB_CACHE.get(key);
        if (img == null) {
            img = new Image(file.toURI().toString(), THUMB_SIZE, THUMB_SIZE, true, true, true);
            THUMB_CACHE.put(key, img);
        }
        return img;
    }
}
