package org.example.lab6;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.UnaryOperator;

public class ImageEditorApp extends Application {
    private static final String APP_NAME = "LAB6";
    private static final String AUTHOR = "Autor: Mateusz Kozera | 281801";

    private final ImageView originalImageView = createImageView();
    private final ImageView processedImageView = createImageView();
    private final ChoiceBox<String> operationChoice = new ChoiceBox<>();
    private final Button executeButton = new Button("Wykonaj");
    private final Button saveButton = new Button("Zapisz obraz");
    private final Button resetButton = new Button("Reset");
    private final Button scaleButton = new Button("Skaluj");
    private final Button rotateLeftButton = new Button("\u21b6 90\u00b0");
    private final Button rotateRightButton = new Button("\u21b7 90\u00b0");

    private StackPane sceneRoot;
    private BufferedImage originalImage;
    private BufferedImage currentImage;
    private boolean hasOperations;

    @Override
    public void start(Stage stage) {
        sceneRoot = new StackPane();
        BorderPane layout = new BorderPane();
        layout.setTop(createHeader());
        layout.setCenter(createContent());
        layout.setBottom(createFooter());
        sceneRoot.getChildren().add(layout);

        configureActions(stage);
        setImageActionsDisabled(true);

        Scene scene = new Scene(sceneRoot, 1180, 760);
        scene.getStylesheets().add(requireNonNullResource("/styles.css"));
        stage.setTitle(APP_NAME);
        stage.setMinWidth(980);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
    }

    private HBox createHeader() {
        Label logo = new Label("PWr");
        logo.getStyleClass().add("logo");
        Label title = new Label(APP_NAME);
        title.getStyleClass().add("title");
        HBox header = new HBox(18, logo, title);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header");
        return header;
    }

    private VBox createContent() {

        Button loadButton = new Button("Wczytaj obraz JPG");
        loadButton.getStyleClass().add("primary");
        loadButton.setOnAction(event -> loadImage(loadButton.getScene().getWindow()));

        operationChoice.getItems().addAll("Negatyw", "Progowanie", "Konturowanie");
        operationChoice.setPrefWidth(220);

        HBox toolbar = new HBox(10, loadButton, operationChoice, executeButton, scaleButton, rotateLeftButton, rotateRightButton, resetButton, saveButton);
        toolbar.setAlignment(Pos.CENTER);
        toolbar.getStyleClass().add("toolbar");

        Label originalLabel = new Label("Obraz oryginalny");
        Label processedLabel = new Label("Obraz po operacjach");
        originalLabel.getStyleClass().add("panel-title");
        processedLabel.getStyleClass().add("panel-title");

        VBox originalBox = new VBox(10, originalLabel, originalImageView);
        VBox processedBox = new VBox(10, processedLabel, processedImageView);
        originalBox.getStyleClass().add("image-panel");
        processedBox.getStyleClass().add("image-panel");
        HBox.setHgrow(originalBox, Priority.ALWAYS);
        HBox.setHgrow(processedBox, Priority.ALWAYS);

        HBox previews = new HBox(18, originalBox, processedBox);
        previews.setAlignment(Pos.CENTER);
        VBox.setVgrow(previews, Priority.ALWAYS);

        VBox content = new VBox(18, toolbar, previews);
        content.setPadding(new Insets(22));
        content.getStyleClass().add("content");
        return content;
    }

    private Label createFooter() {
        Label footer = new Label(AUTHOR);
        footer.getStyleClass().add("footer");
        footer.setMaxWidth(Double.MAX_VALUE);
        footer.setAlignment(Pos.CENTER);
        return footer;
    }

    private void configureActions(Stage stage) {
        executeButton.setOnAction(event -> executeSelectedOperation());
        scaleButton.setOnAction(event -> showScaleDialog(stage));
        rotateLeftButton.setOnAction(event -> applyOperation(() -> rotate(false), "Obr\u00f3cono obraz w lewo", "Nie uda\u0142o si\u0119 obr\u00f3ci\u0107 obrazu."));
        rotateRightButton.setOnAction(event -> applyOperation(() -> rotate(true), "Obr\u00f3cono obraz w prawo", "Nie uda\u0142o si\u0119 obr\u00f3ci\u0107 obrazu."));
        resetButton.setOnAction(event -> resetImage());
        saveButton.setOnAction(event -> showSaveDialog(stage));
    }

    private void loadImage(javafx.stage.Window owner) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Wybierz obraz JPG");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Obrazy JPG", "*.jpg"));
        File file = chooser.showOpenDialog(owner);
        if (file == null) {
            return;
        }
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".jpg")) {
            showToast("Niedozwolony format pliku", ToastType.ERROR);
            return;
        }
        try {
            BufferedImage loaded = ImageIO.read(file);
            if (loaded == null) {
                showToast("Nie uda\u0142o si\u0119 za\u0142adowa\u0107 pliku", ToastType.ERROR);
                return;
            }
            originalImage = toRgb(loaded);
            currentImage = deepCopy(originalImage);
            hasOperations = false;
            updatePreviews();
            setImageActionsDisabled(false);
            operationChoice.setValue(null);
            showToast("Pomy\u015blnie za\u0142adowano plik", ToastType.SUCCESS);
        } catch (IOException exception) {
            showToast("Nie uda\u0142o si\u0119 za\u0142adowa\u0107 pliku", ToastType.ERROR);
        }
    }

    private void executeSelectedOperation() {
        String operation = operationChoice.getValue();
        if (operation == null || operation.isBlank()) {
            showToast("Nie wybrano operacji do wykonania", ToastType.WARNING);
            return;
        }
        switch (operation) {
            case "Negatyw" -> applyOperation(this::negative, "Negatyw zosta\u0142 wygenerowany pomy\u015blnie!", "Nie uda\u0142o si\u0119 wykona\u0107 negatywu.");
            case "Progowanie" -> showThresholdDialog();
            case "Konturowanie" -> applyOperation(this::contour, "Konturowanie zosta\u0142o przeprowadzone pomy\u015blnie!", "Nie uda\u0142o si\u0119 wykona\u0107 konturowania.");
            default -> showToast("Nie wybrano operacji do wykonania", ToastType.WARNING);
        }
    }

    private void showScaleDialog(Stage owner) {
        Stage dialog = modal(owner, "Skalowanie obrazu");
        TextField widthField = numericField(3000, 4);
        TextField heightField = numericField(3000, 4);
        Label widthError = errorLabel();
        Label heightError = errorLabel();

        Button restoreButton = new Button("Oryginalne wymiary");
        restoreButton.setOnAction(event -> {
            widthField.setText(String.valueOf(originalImage.getWidth()));
            heightField.setText(String.valueOf(originalImage.getHeight()));
        });

        Button resizeButton = new Button("Zmie\u0144 rozmiar");
        resizeButton.getStyleClass().add("primary");
        resizeButton.setOnAction(event -> {
            widthError.setText("");
            heightError.setText("");
            if (widthField.getText().isBlank()) {
                widthError.setText("Pole jest wymagane");
            }
            if (heightField.getText().isBlank()) {
                heightError.setText("Pole jest wymagane");
            }
            if (!widthError.getText().isEmpty() || !heightError.getText().isEmpty()) {
                return;
            }
            int width = Integer.parseInt(widthField.getText());
            int height = Integer.parseInt(heightField.getText());
            if (width <= 0 || height <= 0) {
                showToast("Wymiary musz\u0105 by\u0107 wi\u0119ksze od 0", ToastType.ERROR);
                return;
            }
            applyOperation(() -> scale(width, height), "Zmieniono rozmiar obrazu", "Nie uda\u0142o si\u0119 przeskalowa\u0107 obrazu.");
            dialog.close();
        });

        Button cancelButton = new Button("Anuluj");
        cancelButton.setOnAction(event -> {
            widthField.clear();
            heightField.clear();
            dialog.close();
        });

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(8);
        form.addRow(0, new Label("Szeroko\u015b\u0107 [px]"), widthField);
        form.add(widthError, 1, 1);
        form.addRow(2, new Label("Wysoko\u015b\u0107 [px]"), heightField);
        form.add(heightError, 1, 3);
        form.add(restoreButton, 1, 4);
        HBox buttons = new HBox(10, resizeButton, cancelButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        VBox box = new VBox(14, form, buttons);
        box.setPadding(new Insets(20));
        dialog.setScene(new Scene(box, 420, 250));
        dialog.showAndWait();
    }

    private void showThresholdDialog() {
        Stage dialog = modal(null, "Progowanie");
        TextField thresholdField = numericField(255, 3);
        Label error = errorLabel();

        Button execute = new Button("Wykonaj progowanie");
        execute.getStyleClass().add("primary");
        execute.setOnAction(event -> {
            error.setText("");
            if (thresholdField.getText().isBlank()) {
                error.setText("Pole jest wymagane");
                return;
            }
            int threshold = Integer.parseInt(thresholdField.getText());
            applyOperation(() -> threshold(threshold), "Progowanie zosta\u0142o przeprowadzone pomy\u015blnie!", "Nie uda\u0142o si\u0119 wykona\u0107 progowania.");
            dialog.close();
        });

        Button cancel = new Button("Anuluj");
        cancel.setOnAction(event -> dialog.close());

        VBox box = new VBox(10, new Label("Pr\u00f3g (0-255)"), thresholdField, error, new HBox(10, execute, cancel));
        box.setPadding(new Insets(20));
        dialog.setScene(new Scene(box, 360, 180));
        dialog.showAndWait();
    }

    private void showSaveDialog(Stage owner) {
        Stage dialog = modal(owner, "Zapis obrazu");
        TextField filenameField = new TextField();
        filenameField.setPromptText("nazwa-pliku");
        filenameField.setTextFormatter(new TextFormatter<String>(change -> change.getControlNewText().length() <= 100 ? change : null));
        Label info = new Label("Na pliku nie zosta\u0142y wykonane \u017cadne operacje!");
        info.getStyleClass().add("warning-text");
        info.setVisible(!hasOperations);
        Label error = errorLabel();

        Button save = new Button("Zapisz");
        save.getStyleClass().add("primary");
        save.setOnAction(event -> {
            error.setText("");
            String name = filenameField.getText().trim();
            if (name.length() < 3) {
                error.setText("Wpisz co najmniej 3 znaki");
                return;
            }
            if (name.toLowerCase(Locale.ROOT).endsWith(".jpg")) {
                name = name.substring(0, name.length() - 4);
            }
            Path path = picturesDirectory().resolve(name + ".jpg");
            if (Files.exists(path)) {
                showToast("Plik " + path.getFileName() + " ju\u017c istnieje w systemie. Podaj inn\u0105 nazw\u0119 pliku!", ToastType.ERROR);
                return;
            }
            try {
                Files.createDirectories(path.getParent());
                ImageIO.write(toRgb(currentImage), "jpg", path.toFile());
                showToast("Zapisano obraz w pliku " + path.getFileName(), ToastType.SUCCESS);
                dialog.close();
            } catch (IOException | RuntimeException exception) {
                showToast("Nie uda\u0142o si\u0119 zapisa\u0107 pliku " + path.getFileName(), ToastType.ERROR);
            }
        });

        Button cancel = new Button("Anuluj");
        cancel.setOnAction(event -> {
            filenameField.clear();
            error.setText("");
            dialog.close();
        });

        VBox box = new VBox(10, info, new Label("Nazwa pliku"), filenameField, error, new HBox(10, save, cancel));
        box.setPadding(new Insets(20));
        dialog.setScene(new Scene(box, 430, 220));
        dialog.showAndWait();
    }

    private void applyOperation(ImageOperation operation, String successMessage, String errorMessage) {
        if (currentImage == null) {
            showToast("Najpierw wczytaj obraz", ToastType.WARNING);
            return;
        }
        try {
            currentImage = operation.apply();
            hasOperations = true;
            updatePreviews();
            showToast(successMessage, ToastType.SUCCESS);
        } catch (RuntimeException exception) {
            showToast(errorMessage, ToastType.ERROR);
        }
    }

    private void resetImage() {
        if (originalImage == null) {
            showToast("Najpierw wczytaj obraz", ToastType.WARNING);
            return;
        }
        currentImage = deepCopy(originalImage);
        hasOperations = false;
        operationChoice.setValue(null);
        updatePreviews();
        showToast("Przywr\u00f3cono obraz oryginalny", ToastType.SUCCESS);
    }

    private BufferedImage negative() {
        BufferedImage source = deepCopy(currentImage);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int rgb = source.getRGB(x, y);
                int r = 255 - ((rgb >> 16) & 0xff);
                int g = 255 - ((rgb >> 8) & 0xff);
                int b = 255 - (rgb & 0xff);
                source.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }
        return source;
    }

    private BufferedImage threshold(int threshold) {
        BufferedImage output = new BufferedImage(currentImage.getWidth(), currentImage.getHeight(), BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < currentImage.getHeight(); y++) {
            for (int x = 0; x < currentImage.getWidth(); x++) {
                int rgb = currentImage.getRGB(x, y);
                int gray = (int) (0.299 * ((rgb >> 16) & 0xff) + 0.587 * ((rgb >> 8) & 0xff) + 0.114 * (rgb & 0xff));
                int value = gray >= threshold ? 255 : 0;
                output.setRGB(x, y, (value << 16) | (value << 8) | value);
            }
        }
        return output;
    }

    private BufferedImage contour() {
        int width = currentImage.getWidth();
        int height = currentImage.getHeight();
        BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        int[][] gx = {{-1, 0, 1}, {-2, 0, 2}, {-1, 0, 1}};
        int[][] gy = {{-1, -2, -1}, {0, 0, 0}, {1, 2, 1}};
        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                int sx = 0;
                int sy = 0;
                for (int ky = -1; ky <= 1; ky++) {
                    for (int kx = -1; kx <= 1; kx++) {
                        int gray = gray(currentImage.getRGB(x + kx, y + ky));
                        sx += gray * gx[ky + 1][kx + 1];
                        sy += gray * gy[ky + 1][kx + 1];
                    }
                }
                int edge = Math.min(255, (int) Math.sqrt(sx * sx + sy * sy));
                output.setRGB(x, y, (edge << 16) | (edge << 8) | edge);
            }
        }
        return output;
    }

    private BufferedImage scale(int width, int height) {
        BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = output.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.drawImage(currentImage, 0, 0, width, height, null);
        graphics.dispose();
        return output;
    }

    private BufferedImage rotate(boolean clockwise) {
        int width = currentImage.getWidth();
        int height = currentImage.getHeight();
        BufferedImage output = new BufferedImage(height, width, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (clockwise) {
                    output.setRGB(height - 1 - y, x, currentImage.getRGB(x, y));
                } else {
                    output.setRGB(y, width - 1 - x, currentImage.getRGB(x, y));
                }
            }
        }
        return output;
    }

    private void updatePreviews() {
        originalImageView.setImage(toFxImage(originalImage));
        processedImageView.setImage(toFxImage(currentImage));
    }

    private WritableImage toFxImage(BufferedImage image) {
        return image == null ? null : SwingFXUtils.toFXImage(image, null);
    }

    private static ImageView createImageView() {
        ImageView imageView = new ImageView();
        imageView.setPreserveRatio(true);
        imageView.setFitWidth(510);
        imageView.setFitHeight(430);
        imageView.getStyleClass().add("preview");
        return imageView;
    }

    private void setImageActionsDisabled(boolean disabled) {
        executeButton.setDisable(disabled);
        saveButton.setDisable(disabled);
        resetButton.setDisable(disabled);
        scaleButton.setDisable(disabled);
        rotateLeftButton.setDisable(disabled);
        rotateRightButton.setDisable(disabled);
        operationChoice.setDisable(disabled);
    }

    private TextField numericField(int maxValue, int maxLength) {
        TextField field = new TextField();
        UnaryOperator<TextFormatter.Change> filter = change -> {
            String text = change.getControlNewText();
            if (text.isEmpty()) {
                return change;
            }
            if (!text.matches("\\d{0," + maxLength + "}")) {
                return null;
            }
            try {
                int value = Integer.parseInt(text);
                return value <= maxValue ? change : null;
            } catch (NumberFormatException exception) {
                return null;
            }
        };
        field.setTextFormatter(new TextFormatter<>(filter));
        return field;
    }

    private Label errorLabel() {
        Label label = new Label();
        label.getStyleClass().add("error-text");
        return label;
    }

    private Stage modal(Stage owner, String title) {
        Stage dialog = new Stage();
        dialog.setTitle(title);
        dialog.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            dialog.initOwner(owner);
        }
        return dialog;
    }

    private Path picturesDirectory() {
        return Path.of("src", "main", "resources", "output").toAbsolutePath().normalize();
    }

    private void showToast(String message, ToastType type) {
        Label toast = new Label(message);
        toast.getStyleClass().addAll("toast", type.cssClass);
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 78, 0));
        sceneRoot.getChildren().add(toast);
        PauseTransition delay = new PauseTransition(Duration.seconds(2.8));
        delay.setOnFinished(event -> sceneRoot.getChildren().remove(toast));
        delay.play();
    }

    private static BufferedImage deepCopy(BufferedImage source) {
        BufferedImage copy = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = copy.createGraphics();
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();
        return copy;
    }

    private static BufferedImage toRgb(BufferedImage source) {
        if (source.getType() == BufferedImage.TYPE_INT_RGB) {
            return source;
        }
        BufferedImage rgb = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = rgb.createGraphics();
        graphics.setColor(java.awt.Color.WHITE);
        graphics.fillRect(0, 0, source.getWidth(), source.getHeight());
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();
        return rgb;
    }

    private static int gray(int rgb) {
        return (int) (0.299 * ((rgb >> 16) & 0xff) + 0.587 * ((rgb >> 8) & 0xff) + 0.114 * (rgb & 0xff));
    }

    private String requireNonNullResource(String resourcePath) {
        java.net.URL resource = getClass().getResource(resourcePath);
        if (resource == null) {
            throw new IllegalStateException("Brak zasobu aplikacji: " + resourcePath);
        }
        return resource.toExternalForm();
    }

    public static void main(String[] args) {
        launch(args);
    }

    @FunctionalInterface
    private interface ImageOperation {
        BufferedImage apply();
    }

    private enum ToastType {
        SUCCESS("toast-success"),
        ERROR("toast-error"),
        WARNING("toast-warning");

        private final String cssClass;

        ToastType(String cssClass) {
            this.cssClass = cssClass;
        }
    }
}
