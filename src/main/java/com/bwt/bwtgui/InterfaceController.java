package com.bwt.bwtgui;

import BWT.*;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

public class InterfaceController {
    @FXML
    private VBox backBox;
    @FXML
    private ScrollPane tabScroll;
    @FXML
    private HBox backHBox;
    @FXML
    private Label mouseoverLabel;

    private Bytes text;
    private final ArrayList<FullTransform> fullTransforms = new ArrayList<>();
    private WrappedStringDisplay inputWrappedString;
    private final ThreadPoolExecutor threadPool;
    private final ThreadPoolExecutor labelThreadPool;
    private int maxGridSize = 20;
    private Stage stage;

    public Bytes getText() {
        return text;
    }

    private boolean isTextSet = false;

    public void setText(Bytes text) {
        this.text = text;
        isTextSet = true;
    }

    public void quit() {
        this.stage.close();
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    public InterfaceController() {
        setText(new Bytes("banana"));
        int maxThreadsTransforms = Runtime.getRuntime().availableProcessors();
        this.threadPool = (ThreadPoolExecutor) Executors.newFixedThreadPool(maxThreadsTransforms);
        this.labelThreadPool = (ThreadPoolExecutor) Executors.newFixedThreadPool(maxThreadsTransforms);
    }

    public void initialiseNewTransform() {
        FullTransform fullTransform = new FullTransform();
        try {
            fullTransform.setResult(createTransformation(defaultAlphabetOrdering()));
        } catch (BWT.TooManyAlphabetCharactersException e) {
            Alert alert = new Alert(
                    Alert.AlertType.ERROR,
                    "The loaded text has too many characters in its alphabet to construct a BWT\n"
                    + "The number of characters must not exceed 254!",
                    ButtonType.OK
            );
            alert.showAndWait();
            return;
        }
        fullTransforms.add(fullTransform);
        fullTransform.setName("Transform " + (fullTransforms.indexOf(fullTransform)));
        createNewTransform(fullTransform);
    }

    public void addExhaustiveAlphabetOrderings() {
        fullTransforms.clear();

        ArrayList<BWT.Result> results;
        try {
            results = this.threadedTransformCreation(Heaps.getPermutedAlphabets(defaultAlphabetOrdering()), null);
        } catch (ExecutionException | InterruptedException e) {
            throw new RuntimeException(e);
        }
        for (BWT.Result result : results) {
            FullTransform newTransform = new FullTransform();
            newTransform.setResult(result);
            this.fullTransforms.add(newTransform);
            newTransform.setName("Transform " + (fullTransforms.indexOf(newTransform)));
            createNewTransform(newTransform);
        }
    }

    public void orderTransformsByName() {
        fullTransforms.sort(Comparator.comparing(FullTransform::getName));
        this.redrawAllTransforms();
    }

    public void orderTransformsByOrdering() {
        fullTransforms.sort(Comparator.comparing(t0 -> t0.getOrder().toString()));
        this.redrawAllTransforms();
    }

    public void orderTransformsByNumberRuns() {
        fullTransforms.sort(Comparator.comparingInt(t0 -> {
            ArrayList<Byte> characters = new ArrayList<>();
            ArrayList<Integer> count = new ArrayList<>();
            RLE.encode(t0.getResult().getTransformedText(), characters, count);
            return characters.size();
        }));
        this.redrawAllTransforms();
    }

    public void createNewTransform(FullTransform fullTransform) {
        backHBox.setSpacing(20);
        Insets inset = new Insets(20);
        tabScroll.setPadding(inset);

        GridPane gridPane = new GridPane();
        TitledPane titledPane = new TitledPane();
        GridPane buttonsGrid = new GridPane();
        VBox vBox = new VBox();

        gridPane.getChildren().clear();
        gridPane.autosize();
        gridPane.setHgap(5);
        gridPane.setVgap(5);
        gridPane.setPrefSize(getGridSize() * 20, getGridSize() * 20);

        Button upButton = new Button("\uD83E\uDC15");
        upButton.getStyleClass().add("directionArrow");
        upButton.setOnMouseClicked(event -> {
            if (fullTransform.getyToDisplay() > 0) {
                fullTransform.setyToDisplay(fullTransform.getyToDisplay() - 1);
                goToGridLocation(fullTransform);
            }
        });
        Tooltip.install(upButton, new Tooltip("Go up one row in transform"));

        Button downButton = new Button("\uD83E\uDC17");
        downButton.getStyleClass().add("directionArrow");
        downButton.setOnMouseClicked(event -> {
            if (fullTransform.getyToDisplay() < fullTransform.getResult().length() - getGridSize()) {
                fullTransform.setyToDisplay(fullTransform.getyToDisplay() + 1);
                goToGridLocation(fullTransform);
            }
        });
        Tooltip.install(downButton, new Tooltip("Go down one row in transform"));

        Button leftButton = new Button("\uD83E\uDC14");
        leftButton.getStyleClass().add("directionArrow");
        leftButton.setOnMouseClicked(event -> {
            if (fullTransform.getxToDisplay() > 0) {
                fullTransform.setxToDisplay(fullTransform.getxToDisplay() - 1);
                goToGridLocation(fullTransform);
            }
        });
        Tooltip.install(leftButton, new Tooltip("Go left one row in transform"));

        Button rightButton = new Button("\uD83E\uDC16");
        rightButton.getStyleClass().add("directionArrow");
        rightButton.setOnMouseClicked(event -> {
            if (fullTransform.getxToDisplay() < fullTransform.getResult().length() - getGridSize()) {
                fullTransform.setxToDisplay(fullTransform.getxToDisplay() + 1);
                goToGridLocation(fullTransform);
            }
        });
        Tooltip.install(rightButton, new Tooltip("Go right one row in transform"));

        Button maxUpButton = new Button("⭱");
        maxUpButton.getStyleClass().add("directionArrow");
        maxUpButton.setOnMouseClicked(event -> {
            fullTransform.setyToDisplay(0);
            goToGridLocation(fullTransform);
        });
        Tooltip.install(maxUpButton, new Tooltip("Go to top edge of transform"));

        Button maxDownButton = new Button("⭳");
        maxDownButton.getStyleClass().add("directionArrow");
        maxDownButton.setOnMouseClicked(event -> {
            fullTransform.setyToDisplay(fullTransform.getResult().length() - getGridSize());
            goToGridLocation(fullTransform);
        });
        Tooltip.install(maxDownButton, new Tooltip("Go to bottom edge of transform"));

        Button maxLeftButton = new Button("⭰");
        maxLeftButton.getStyleClass().add("directionArrow");
        maxLeftButton.setOnMouseClicked(event -> {
            fullTransform.setxToDisplay(0);
            goToGridLocation(fullTransform);
        });
        Tooltip.install(maxLeftButton, new Tooltip("Go to left edge of transform"));

        Button maxRightButton = new Button("⭲");
        maxRightButton.getStyleClass().add("directionArrow");
        maxRightButton.setOnMouseClicked(event -> {
            fullTransform.setxToDisplay(fullTransform.getResult().length() - getGridSize());
            goToGridLocation(fullTransform);
        });
        Tooltip.install(maxRightButton, new Tooltip("Go to right edge of transform"));

        Button nextRunSameChar = new Button("↧");
        nextRunSameChar.getStyleClass().add("directionArrow");
        nextRunSameChar.setOnMouseClicked(event -> {
            // find the location of the next char in the last row
            Byte endByte = fullTransform.getResult().getTransformedText().get(fullTransform.getyToDisplay());
            while (Objects.equals(fullTransform.getResult().getTransformedText().get(fullTransform.getyToDisplay()), endByte)
                    && fullTransform.getyToDisplay() <= fullTransform.getResult().length() - getGridSize() - 1) {
                fullTransform.setyToDisplay(fullTransform.getyToDisplay() + 1);
            }
//            while(fullTransform.getResult().getTransformedText().get(fullTransform.getResult().length() - 1) != endByte && fullTransform.getyToDisplay()<=fullTransform.getResult().length()){
//                fullTransform.setyToDisplay(fullTransform.getyToDisplay()+1);
//            }
            goToGridLocation(fullTransform);
        });
        Tooltip.install(nextRunSameChar, new Tooltip("Go to the next run of characters in the last column"));

        Button lastRunSameChar = new Button("↥");
        lastRunSameChar.getStyleClass().add("directionArrow");
        lastRunSameChar.setOnMouseClicked(event -> {
            // find the location of the next char in the last row
            Byte endByte = fullTransform.getResult().getTransformedText().get(fullTransform.getyToDisplay());
            while (Objects.equals(fullTransform.getResult().getTransformedText().get(fullTransform.getyToDisplay()), endByte)
                    && fullTransform.getyToDisplay() > 0) {
                fullTransform.setyToDisplay(fullTransform.getyToDisplay() - 1);
            }
//            while(fullTransform.getResult().getTransformedText().get(fullTransform.getResult().length() - 1) != endByte && fullTransform.getyToDisplay()<=fullTransform.getResult().length()){
//                fullTransform.setyToDisplay(fullTransform.getyToDisplay()+1);
//            }
            goToGridLocation(fullTransform);
        });
        Tooltip.install(lastRunSameChar, new Tooltip("Go to the previous run of characters in the last column"));


        Button queryButton = new Button("\uD83D\uDD0D");
        queryButton.getStyleClass().add("directionArrow");
        queryButton.setOnMouseClicked(event -> {
            TextField textField = new TextField();
            Button endOfPrefixes = new Button("▼");
            Tooltip.install(endOfPrefixes, new Tooltip("Final prefix location"));
            Button startOfPrefixes = new Button("▲");
            Tooltip.install(startOfPrefixes, new Tooltip("First prefix location"));
            buttonsGrid.add(textField, 0, 21, 7, 1);
            buttonsGrid.add(startOfPrefixes, 7, 21, 1, 1);
            buttonsGrid.add(endOfPrefixes, 8, 21, 1, 1);

            endOfPrefixes.setOnAction(event1 -> {
                BWT.QueryableBWT query = new BWT.QueryableBWT(fullTransform.getResult());
                ArrayList<BWT.QueryableBWT.QueryResult> resultArrayList = query.query(new Bytes(replaceHexCharacters(textField.getText())), BWT.QueryableBWT.QueryModifier.ReturnRowIndexes);
//                for (BWT.QueryableBWT.QueryResult queryResult : resultArrayList) {
//                    System.out.println(queryResult.originalIndex);
//                }
                if (!resultArrayList.isEmpty()) {
                    if (resultArrayList.get(resultArrayList.size() - 1).originalIndex < fullTransform.getResult().length() - getGridSize()) {
                        fullTransform.setyToDisplay(resultArrayList.get(resultArrayList.size() - 1).originalIndex);
                        goToGridLocation(fullTransform);
                    } else {
                        fullTransform.setyToDisplay(fullTransform.getResult().length() - getGridSize());
                        goToGridLocation(fullTransform);
                    }
                }
            });
            startOfPrefixes.setOnAction(event1 -> {
                BWT.QueryableBWT query = new BWT.QueryableBWT(fullTransform.getResult());
                ArrayList<BWT.QueryableBWT.QueryResult> resultArrayList = query.query(new Bytes(replaceHexCharacters(textField.getText())), BWT.QueryableBWT.QueryModifier.ReturnRowIndexes);
//                for (BWT.QueryableBWT.QueryResult queryResult : resultArrayList) {
//                    System.out.println(queryResult.originalIndex);
//                }
                if (!resultArrayList.isEmpty()) {
                    if (resultArrayList.get(0).originalIndex < fullTransform.getResult().length() - getGridSize()) {
                        fullTransform.setyToDisplay(resultArrayList.get(0).originalIndex);
                        goToGridLocation(fullTransform);
                    } else {
                        fullTransform.setyToDisplay(fullTransform.getResult().length() - getGridSize());
                        goToGridLocation(fullTransform);
                    }
                }
            });
        });
        Tooltip t = new Tooltip("Find locations of a specified prefix");
        Tooltip.install(queryButton, t);
        t.setShowDelay(Duration.millis(200));

        buttonsGrid.add(gridPane, 0, 0, 20, 20);
        buttonsGrid.add(maxLeftButton, 0, 20, 1, 1);
        buttonsGrid.add(leftButton, 1, 20, 1, 1);
        buttonsGrid.add(maxUpButton, 2, 20, 1, 1);
        buttonsGrid.add(upButton, 3, 20, 1, 1);
        buttonsGrid.add(queryButton, 4, 20, 1, 1);
        buttonsGrid.add(downButton, 5, 20, 1, 1);
        buttonsGrid.add(maxDownButton, 6, 20, 1, 1);
        buttonsGrid.add(rightButton, 7, 20, 1, 1);
        buttonsGrid.add(maxRightButton, 8, 20, 1, 1);
        buttonsGrid.add(nextRunSameChar, 9, 20, 1, 1);
        buttonsGrid.add(lastRunSameChar, 10, 20, 1, 1);
        buttonsGrid.setVgap(2);
        buttonsGrid.setHgap(2);
//        for(Node node: buttonsGrid.getChildren()){
//            buttonsGrid.getRowConstraints().add(new RowConstraints(100/buttonsGrid.getRowCount()));
//            //buttonsGrid.getColumnCount().add(new ColumnConstraints(100/buttonsGrid.getColumnCount()));
//        }

        titledPane.setContent(buttonsGrid);
        titledPane.setText(fullTransform.getName());
        titledPane.setOnKeyPressed(event -> updateGrid(fullTransform));
        titledPane.setOnMouseClicked(event -> {
            /// TODO: is this run every time the mouse is clicked? Can it just run once?
            addTransformContextMenu(fullTransform, titledPane, event);
        });
        vBox.getChildren().add(titledPane);

        inputWrappedString = new WrappedStringDisplay(text, fullTransform.getResult().getEndMarker());

        fullTransform.setGridPane(gridPane);
        fullTransform.setButtonsGrid(buttonsGrid);
        fullTransform.setTitledPane(titledPane);
        fullTransform.setvBox(vBox);
        vBox.setSpacing(2);

        backHBox.getChildren().add(vBox);

        //createSuffixIndexes();
        goToGridLocation(fullTransform);

        backBox.widthProperty().addListener(observable -> {
            tabScroll.prefHeightProperty().bind(backBox.heightProperty());
            tabScroll.prefWidthProperty().bind(backBox.widthProperty());
            backHBox.prefWidthProperty().bind(backBox.widthProperty());
            backHBox.prefHeightProperty().bind(backBox.heightProperty());
        });
        displayStats(fullTransform);

        fullTransform.setHighlightedGridPane(new GridPane());
        fullTransform.setScrollPane(new ScrollPane());
        fullTransform.setHighlightedvBox(new VBox());
        fullTransform.setHighlightedTitlePane(new TitledPane());
        fullTransform.getHighlightedTitlePane().setExpanded(false);

        fullTransform.getScrollPane().setContent(fullTransform.getHighlightedGridPane());
        fullTransform.getHighlightedvBox().getChildren().add(fullTransform.getScrollPane());
        fullTransform.getHighlightedTitlePane().setContent(fullTransform.getHighlightedvBox());
        fullTransform.getvBox().getChildren().add(fullTransform.getHighlightedTitlePane());
        fullTransform.getHighlightedTitlePane().setText(fullTransform.getTitledPane().getText() + " highlighted rows");
        fullTransform.getHighlightedTitlePane().setPrefWidth(getGridSize() * 20);
        //fullTransform.getHighlightedTitlePane().setMaxHeight( getGridSize() * 20);

        if (fullTransform.getHighlightedRowsIndexes() == null) {
            fullTransform.setHighlightedRowsIndexes(new ArrayList<>());
        }

        fullTransform.getHighlightedTitlePane().setVisible(fullTransform.getHighlightedRowsIndexes() != null &&
                !fullTransform.getHighlightedRowsIndexes().isEmpty());
        if (fullTransform.getHighlightedRowsIndexes() != null && !fullTransform.getHighlightedRowsIndexes().isEmpty()) {
            this.updateTransformHighlightedRows(fullTransform);
        }

        fullTransform.setAccordion(new Accordion());
        fullTransform.getvBox().getChildren().add(fullTransform.getAccordion());
    }

    String replaceHexCharacters(String input) {
        Matcher matcher = Pattern.compile("(0x..)").matcher(input);
        return matcher.replaceAll(matchResult -> {
            String match = matchResult.group(1);
            byte b = (byte) ((Character.digit(match.charAt(2), 16) << 4)
                    + Character.digit(match.charAt(3), 16));
            return String.valueOf((char) b);
        });
    }

    private void redrawAllTransforms() {
        /// TODO: do this by moving the transforms instead as elements in the backHBox and not redrawing everything
        this.backHBox.getChildren().clear();
        for (FullTransform transform : this.fullTransforms) {
            this.createNewTransform(transform);
        }
    }

    private void addTransformContextMenu(FullTransform fullTransform, TitledPane titledPane, MouseEvent event) {
        ContextMenu contextMenu = new ContextMenu();

        MenuItem gotoX = new MenuItem("Change window x position");
        gotoX.setOnAction(event1 -> changeXCoordinate(fullTransform));

        MenuItem gotoY = new MenuItem("Change window y position");
        gotoY.setOnAction(event1 -> changeYCoordinate(fullTransform));

        MenuItem rename = getRenameMenuItem(fullTransform);

        int index = fullTransforms.indexOf(fullTransform);

        MenuItem delete = new MenuItem("Delete Transform");
        delete.setOnAction(event1 -> {
            fullTransforms.remove(index);
            this.redrawAllTransforms();
        });

        MenuItem moveLeft = new MenuItem("Move Left");
        MenuItem moveFront = new MenuItem("Move to front");
        if (index == 0) {
            moveLeft.setDisable(true);
            moveFront.setDisable(true);
        } else {
            moveLeft.setDisable(false);
            moveFront.setDisable(false);
            moveLeft.setOnAction(event1 -> {
                FullTransform transform = fullTransforms.remove(index);
                fullTransforms.add(index - 1, transform);
                this.redrawAllTransforms();
            });
            moveFront.setOnAction(event1 -> {
                FullTransform transform = fullTransforms.remove(index);
                fullTransforms.add(0, transform);
                this.redrawAllTransforms();
            });
        }

        MenuItem moveRight = new MenuItem("Move Right");
        MenuItem moveBack = new MenuItem("Move to back");
        if (index == fullTransforms.size() - 1) {
            moveRight.setDisable(true);
            moveBack.setDisable(true);
        } else {
            moveRight.setDisable(false);
            moveBack.setDisable(false);
            moveRight.setOnAction(event1 -> {
                FullTransform transform = fullTransforms.remove(index);
                fullTransforms.add(index + 1, transform);
                this.redrawAllTransforms();
            });
            moveBack.setOnAction(event1 -> {
                FullTransform transform = fullTransforms.remove(index);
                fullTransforms.add(transform);
                this.redrawAllTransforms();
            });
        }

        Menu move = new Menu("Move");
        move.getItems().addAll(List.of(
                moveLeft,
                moveFront,
                moveRight,
                moveBack
        ));

        contextMenu.getItems().addAll(List.of(
                gotoX,
                gotoY,
                rename,
                delete,
                move
        ));

        if (event.getButton() == MouseButton.SECONDARY) {
            titledPane.setContextMenu(contextMenu);
        }
    }

    private MenuItem getRenameMenuItem(FullTransform fullTransform) {
        MenuItem rename = new MenuItem("Rename Transform");
        rename.setOnAction(event1 -> {
            FXMLLoader fxmlLoader = new FXMLLoader(InterfaceController.class.getResource("rename-transform.fxml"));
            Scene scene;
            try {
                scene = new Scene(fxmlLoader.load(), 600,  250);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle("Rename transform");
            stage.initModality(Modality.NONE);
            stage.initOwner(backBox.getScene().getWindow());
            stage.show();

            RenameTransformController controller = fxmlLoader.getController();
            controller.setTransform(fullTransform);
            controller.setStage(stage);
            controller.onRename(this::onRenameAction);
        });
        return rename;
    }

    public Void onRenameAction(FullTransform fullTransform) {
        fullTransform.getTitledPane().setText(fullTransform.getName());
        fullTransform.getHighlightedTitlePane().setText(fullTransform.getName() + " highlighted rows");

        return null;
    }


    private void changeXCoordinate(FullTransform fullTransform) {
        FXMLLoader fxmlLoader = new FXMLLoader(InterfaceController.class.getResource("moveTransformWindowCoordinate.fxml"));
        Scene scene;
        try {
            scene = new Scene(fxmlLoader.load(), 280,  230);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        Stage stage = new Stage();
        stage.setScene(scene);
        stage.setTitle("Move transform window x coordinate");
        stage.initModality(Modality.NONE);
        stage.initOwner(backBox.getScene().getWindow());
        stage.show();

        MoveTransformWindowDialogueController controller = fxmlLoader.getController();
        controller.setStage(stage);
        controller.setInfoText("Max X coordinate: " + (fullTransform.getResult().length() - getGridSize() + 1));
        controller.setValidator(value -> {
            boolean isValid = value >= 0 && value < fullTransform.getResult().length() - getGridSize() + 1;
            String error = "";
            if (!isValid) {
                error = "Invalid range";
            }
            return new MoveTransformWindowDialogueController.Validation(isValid, error);
        });
        controller.onSubmit(value -> {
            fullTransform.setxToDisplay(value);
            goToGridLocation(fullTransform);
            return null;
        });
    }

    private void changeYCoordinate(FullTransform fullTransform) {
        FXMLLoader fxmlLoader = new FXMLLoader(InterfaceController.class.getResource("moveTransformWindowCoordinate.fxml"));
        Scene scene;
        try {
            scene = new Scene(fxmlLoader.load(), 280,  230);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        Stage stage = new Stage();
        stage.setScene(scene);
        stage.setTitle("Move transform window y coordinate");
        stage.initModality(Modality.NONE);
        stage.initOwner(backBox.getScene().getWindow());
        stage.show();

        MoveTransformWindowDialogueController controller = fxmlLoader.getController();
        controller.setStage(stage);
        controller.setInfoText("Max Y coordinate: " + (fullTransform.getResult().length() - getGridSize() + 1));
        controller.setValidator(value -> {
            boolean isValid = value >= 0 && value < fullTransform.getResult().length() - getGridSize() + 1;
            String error = "";
            if (!isValid) {
                error = "Invalid range";
            }
            return new MoveTransformWindowDialogueController.Validation(isValid, error);
        });
        controller.onSubmit(value -> {
            fullTransform.setyToDisplay(value);
            goToGridLocation(fullTransform);
            return null;
        });
    }

    public void changeInputText() {
        File file = _chooseFile(null);
        if (file == null) {
            return;
        }
        try {
            this.text = new Bytes(Files.readAllBytes(Paths.get(file.getAbsolutePath())));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        if (this.text.length() > 0 && this.text.get(this.text.length() - 1) == '\n') {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Remove trailing newline characters?",
                    ButtonType.YES, ButtonType.NO);
            alert.setTitle("Remove training newline characters?");
            Optional<ButtonType> result = alert.showAndWait();

            if (result.isPresent() && result.get() == ButtonType.YES) {
                int numNewlines = 0;
                for (int i = this.text.length() - 1; i > 0; i--) {
                    if (this.text.get(i) == '\n' || this.text.get(i) == '\r') {
                        numNewlines++;
                    }
                }
                this.text = this.text.slice(0, this.text.length() - numNewlines);
            }
        }

        _createTransformsFromLoadedText();
    }

    private ArrayList<Byte> addRemainingAlphabet(ArrayList<Byte> alphabetOrdering) {
        for (Byte b : text) {
            if (!alphabetOrdering.contains(b)) {
                alphabetOrdering.add(b);
            }
        }
        return alphabetOrdering;
    }

    private void _createTransformsFromLoadedText() {
        ArrayList<FullTransform> fullTransformsCopy = new ArrayList<>(fullTransforms);
        this.fullTransforms.clear();
        this.backHBox.getChildren().clear();

        ArrayList<ArrayList<Byte>> orderings = new ArrayList<>();
        for (FullTransform fullTransform : fullTransformsCopy) {
            // make new alphabet ordering
            // get new end marker
            // keep as much of previous ordering in as required in same order it used  to be
            ArrayList<Byte> tempAlphabet;
            tempAlphabet = fullTransform.getResult().getOrdering().getTotalOrdering();
            tempAlphabet.addAll(addRemainingAlphabet(defaultAlphabetOrdering()));
            tempAlphabet.remove(fullTransform.getResult().getEndMarker());
        }

        ArrayList<BWT.Result> results;
        try {
            results = threadedTransformCreation(orderings, null);
        } catch (ExecutionException | InterruptedException e) {
            throw new RuntimeException(e);
        }
        for (BWT.Result result : results) {
            FullTransform newTransform = new FullTransform();
            newTransform.setResult(result);
            this.fullTransforms.add(newTransform);
            newTransform.setName("Transform " + (fullTransforms.indexOf(newTransform)));
            createNewTransform(newTransform);
        }
    }

    private File _chooseFile(List<FileChooser.ExtensionFilter> filters) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Open File");
        if (filters != null) {
            fileChooser.getExtensionFilters().addAll(filters);
        }
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("All Files", "*.*", "*"));
        File file = fileChooser.showOpenDialog(this.backBox.getScene().getWindow());
        fileChooser.setInitialDirectory(new File(System.getProperty("user.home")));
        return file;
    }

    public void loadFromFasta(ActionEvent actionEvent) {
        ArrayList<String> extensionList = new ArrayList<>(List.of("*.fasta", "*.fas", "*.fa", "*.fna", "*.ffn", "*.faa",
                "*.mpfa", "*.frn"));
        ArrayList<String> gzExtensionList = new ArrayList<>();
        for (String extension : extensionList) {
            gzExtensionList.add(extension + ".gz");
        }
        extensionList.addAll(gzExtensionList);

        File file = _chooseFile(List.of(
                new FileChooser.ExtensionFilter("FASTA file", extensionList)
        ));
        if (file == null) {
            return;
        }
        HashMap<String, String> sequences;
        try {
            int index = file.getName().lastIndexOf(".");
            if (index < 0) {
                // unreachable
                return;
            }
            String extension = file.getName().substring(index);
            if (extension.equals(".gz")) {
                GZIPInputStream gzipInputStream = new GZIPInputStream(
                        new FileInputStream(Paths.get(file.getAbsolutePath()).toFile()));
                BufferedReader reader = new BufferedReader(new InputStreamReader(gzipInputStream));

                sequences = FastaHelper.fastaToMap(reader);
            } else {
                sequences = FastaHelper.fastaToMap(Paths.get(file.getAbsolutePath()).toString());
            }
            if (sequences.isEmpty()) {
                return;
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        FXMLLoader fxmlLoader = new FXMLLoader(InterfaceController.class.getResource("loadFromFasta.fxml"));
        Scene scene;
        try {
            scene = new Scene(fxmlLoader.load(), 600,  400);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        Stage stage = new Stage();
        stage.setScene(scene);
        stage.setTitle("Load FASTA sequence");
        stage.initModality(Modality.NONE);
        stage.initOwner(backBox.getScene().getWindow());
        stage.show();

        LoadFastaController controller = fxmlLoader.getController();
        controller.setStage(stage);
        controller.setSequenceNames(new ArrayList<>(sequences.keySet()));
        controller.setSequenceValues(new ArrayList<>(sequences.values()));
        controller.setFilename(file.getName());
        controller.onSubmit(this::onSubmitFastaSequenceSelection);
    }

    private Void onSubmitFastaSequenceSelection(String data) {
        this.text = new Bytes(data);
        this._createTransformsFromLoadedText();

        return null;
    }

    public void showLoadDataDialogue() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Open Resource File");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Zip Files (*.zip)", "*.zip"));
        File file = fileChooser.showOpenDialog(this.backBox.getScene().getWindow());

        if (file == null) {
            return;
        }
        AlphabetDataFileHelper helper;
        try {
            helper = AlphabetDataFileHelper.fromFile(file);
        } catch (IOException e) {
            /// TODO: show popup that says invalid file
            throw new RuntimeException(e);
        }

        this.fullTransforms.clear();
        this.redrawAllTransforms();
        System.gc();

        if (helper.hasData()) {
            /// TODO: show ask dialogue if you want just orderings or text and orderings
            this.text = helper.getData();
        }

        /// TODO: put this loading into a thread pool since the file select dialogue never closes while this is running
        LinkedHashMap<String, BWT.Result> loadedCachedTransforms = new LinkedHashMap<>();
        ArrayList<ArrayList<Byte>> pendingOrderings = new ArrayList<>();
        for (Map.Entry<String, ArrayList<Byte>> entry : helper.getOrderings().entrySet()) {
            if (helper.hasCachedTransform(entry.getKey())) {
                try {
                    loadedCachedTransforms.put(entry.getKey(), helper.getCachedTransform(entry.getKey()));
                } catch (IOException e) {
                    /// TODO: popup failing to load data from file cache, recover by adding an ordering to the list of pending transforms
                    pendingOrderings.add(entry.getValue());
                }
            } else {
                pendingOrderings.add(entry.getValue());
            }
        }

        /// TODO: show options for loading the data file, max threads etc

        FXMLLoader fxmlLoader = new FXMLLoader(InterfaceController.class.getResource("loadingDialogue.fxml"));
        Scene scene;
        try {
            scene = new Scene(fxmlLoader.load(), 600, 130);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        Stage stage = new Stage();
        stage.setScene(scene);
        stage.setTitle("Loading Transforms");
        stage.initModality(Modality.WINDOW_MODAL);
        stage.initOwner(backBox.getScene().getWindow());
        stage.show();

        LoadingDialogueController loadingDialogueController = fxmlLoader.getController();
        Task<ArrayList<BWT.Result>> task = new Task<>() {
            @Override
            protected ArrayList<BWT.Result> call() throws ExecutionException, InterruptedException {
                return threadedTransformCreation(pendingOrderings, i -> {
                    updateProgress(i, pendingOrderings.size());
                    return null;
                });
            }
        };
        task.setOnSucceeded(event -> {
            displayLoadedTransformData(helper, loadedCachedTransforms, task.getValue());
            stage.close();
        });
        task.setOnCancelled(event -> stage.close());
        loadingDialogueController.setTask(task);
    }

    private void displayLoadedTransformData(AlphabetDataFileHelper helper,
                                            LinkedHashMap<String, BWT.Result> loadedCachedTransforms,
                                            ArrayList<BWT.Result> results) {
        fullTransforms.clear();
        backHBox.getChildren().clear();
        /* we need the results to appear in the same order as they are saved in the data file since we may
           have some orderings that do not have saved cache data */
        int nonCacheIndex = 0;
        int index = 0;
        for (String key : helper.getSortedOrderings()) {
            BWT.Result result;
            if (loadedCachedTransforms.containsKey(key)) {
                result = loadedCachedTransforms.get(key);
            } else {
                result = results.get(nonCacheIndex);
                nonCacheIndex += 1;
            }
            FullTransform newTransform = new FullTransform();
            newTransform.setResult(result);
            this.fullTransforms.add(newTransform);
            newTransform.setName(key);
            newTransform.setHighlightedRowsIndexes(helper.getHighlightedRows(index));
            createNewTransform(newTransform);
            this.updateTransformHighlightedRows(newTransform);
            index++;
        }
    }

    public void saveData() {
        this._saveData(false);
    }

    public void saveDataCached() {
        this._saveData(true);
    }

    public void _saveData(boolean cacheBWTs) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Resource File");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Zip Files (*.zip)", "*.zip"));
        File file = fileChooser.showSaveDialog(this.backBox.getScene().getWindow());

        if (file == null) {
            return;
        }

        String fpath = file.getAbsolutePath();
        if (!fpath.matches("^.*\\..*")) {
            if (fpath.matches("^.*\\.")) {
                file = new File(fpath + "zip");
            } else {
                file = new File(fpath + ".zip");
            }
        }

        AlphabetDataFileHelper helper = new AlphabetDataFileHelper();
        helper.setData(this.text);
        int index = 0;
        /// TODO: show a popup on saving for setting options
        for (FullTransform transformData : this.fullTransforms) {
            ArrayList<Byte> ordering = transformData.getResult().getOrdering().getTotalOrdering();
            ordering.remove(transformData.getResult().getEndMarker());
            String orderingName = transformData.getName();
            helper.addOrdering(orderingName, ordering, index);
            if (cacheBWTs) {
                helper.addCachedTransform(orderingName, transformData.getResult());
            }
            helper.addHighlightedRows(index, transformData.getHighlightedRowsIndexes());
            index += 1;
        }

        FXMLLoader fxmlLoader = new FXMLLoader(InterfaceController.class.getResource("loadingDialogue.fxml"));
        Scene scene;
        try {
            scene = new Scene(fxmlLoader.load(), 600, 130);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        Stage stage = new Stage();
        stage.setScene(scene);
        stage.setTitle("Saving Data");
        stage.initModality(Modality.WINDOW_MODAL);
        stage.initOwner(backBox.getScene().getWindow());
        stage.show();

        LoadingDialogueController loadingDialogueController = fxmlLoader.getController();
        Task<Void> task = getFileSaveTask(file, helper, stage);
        loadingDialogueController.setTask(task);
    }

    private static Task<Void> getFileSaveTask(File file, AlphabetDataFileHelper helper, Stage stage) {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                try {
                    helper.toFile(file, i -> {
                        updateProgress(i, helper.getCallbackSize());
                        return null;
                    });
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                return null;
            }
        };
        task.setOnSucceeded(event -> stage.close());
        task.setOnCancelled(event -> stage.close());
        return task;
    }

    public void displayStats(FullTransform fullTransform) {
        if (fullTransform.getvBox().getChildren().contains(fullTransform.getAlphabetLabel())) {
            fullTransform.getvBox().getChildren().remove(1, 6);
        }
        ArrayList<Byte> ordering = fullTransform.getOrderWithoutEndmarker();
        fullTransform.setAlphabetLabel(new Button("Alphabet:"));
        fullTransform.getAlphabetLabel().setWrapText(true);
        fullTransform.getAlphabetLabel().setOnAction(event -> changeAlphabetOrderingModelAction(fullTransform, ordering));
        BWT.Result result2 = fullTransform.getResult();

        fullTransform.setEndMarkerLabel(new Label("End marker:    " + (Bytes.byteToRepresentableHex(result2.getEndMarker()))));
        BWT.Result result1 = fullTransform.getResult();

        fullTransform.setOriginalSizeLabel(new Label("Original size: " + result1.getTransformedText().length()));

        fullTransform.setOriginalTextRowLabel(new Label("Input text index: " + result1.getInputTextRowIndex()));

        fullTransform.setRLESizeLabel(new Label());
        fullTransform.setRunsLabel(new Label());

        labelThreadPool.submit(() -> {
            BWT.Result result = fullTransform.getResult();
            fullTransform.getRLESizeLabel().setText("RLE size:      " + Fitness.fitnessRLE(result));
            ArrayList<Byte> characters = new ArrayList<>();
            ArrayList<Integer> count = new ArrayList<>();
            RLE.encode(fullTransform.getResult().getTransformedText(), characters, count);
            fullTransform.getRunsLabel().setText("Num of runs:   " + characters.size());
        });

        StringBuilder sb = new StringBuilder();
        for (Iterator<Byte> iterator = ordering.iterator(); iterator.hasNext(); ) {
            Byte b = iterator.next();
            sb.append(Bytes.byteToRepresentableHex(b));
            if (iterator.hasNext()) {
                sb.append("<");
            }
        }

        fullTransform.getvBox().getChildren().addAll(
                fullTransform.getAlphabetLabel(),
                new Label(sb.toString()),
                fullTransform.getEndMarkerLabel(),
                fullTransform.getOriginalSizeLabel(),
                fullTransform.getRLESizeLabel(),
                fullTransform.getRunsLabel(),
                fullTransform.getOriginalTextRowLabel()
        );
    }

    private void changeAlphabetOrderingModelAction(FullTransform fullTransform, ArrayList<Byte> ordering) {
        FXMLLoader fxmlLoader = new FXMLLoader(InterfaceController.class.getResource("changeAlphabetOrderingDialogue.fxml"));
        Scene scene;
        try {
            scene = new Scene(fxmlLoader.load(), 325,  300);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        Stage stage = new Stage();
        stage.setScene(scene);
        stage.setTitle("Change alphabet ordering");
        stage.initModality(Modality.WINDOW_MODAL);
        stage.initOwner(backBox.getScene().getWindow());
        stage.show();

        ChangeAlphabetOrderingDialogueController controller = fxmlLoader.getController();
        controller.setStage(stage);
        controller.setFullTransforms(this.fullTransforms);
        controller.setText(this.getText());
        controller.onSubmit(newAlphabetOrder -> {
            int transformIndex = fullTransforms.indexOf(fullTransform);
            FullTransform newTransform = new FullTransform();
            fullTransforms.set(transformIndex, newTransform);
            newTransform.setResult(createTransformation(newAlphabetOrder));
            newTransform.setName(fullTransform.getName());
            newTransform.setHighlightedRowsIndexes(fullTransform.getHighlightedRowsIndexes());
            createNewTransform(newTransform);
            this.updateTransformHighlightedRows(fullTransform);
            this.redrawAllTransforms();

            return null;
        });
        controller.setCurrentOrdering(ordering, defaultAlphabetOrdering(), fullTransform);
    }

    private void updateTransformHighlightedRows(FullTransform fullTransform) {
        fullTransform.getHighlightedGridPane().getChildren().clear();
        int i = 0;
        if (fullTransform.getHighlightedRowsIndexes() != null) {
            for (int y : fullTransform.getHighlightedRowsIndexes()) {
                addHighlightedRow(fullTransform, y, i);
                i++;
            }
        }
    }

    public void updateGrid(FullTransform fullTransform) {
        if (!isTextSet) {
            return;
        }
        fullTransform.getTitledPane().setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.LEFT) {
                if (fullTransform.getxToDisplay() > 0) {
                    fullTransform.setxToDisplay(fullTransform.getxToDisplay() - 1);
                }
            } else if (event.getCode() == KeyCode.RIGHT) {
                if (fullTransforms.get(0).getResult().length() - getGridSize() > fullTransform.getxToDisplay()) {
                    fullTransform.setxToDisplay(fullTransform.getxToDisplay() + 1);
                }
            } else if (event.getCode() == KeyCode.UP) {
                if (fullTransform.getyToDisplay() > 0) {
                    fullTransform.setyToDisplay(fullTransform.getyToDisplay() - 1);
                }
            } else if (event.getCode() == KeyCode.DOWN) {
                if (fullTransforms.get(0).getResult().length() - getGridSize() > fullTransform.getyToDisplay()) {
                    fullTransform.setyToDisplay(fullTransform.getyToDisplay() - 1);
                }
            }
        });
    }

    public void addCharToAccordion(FullTransform fullTransform, Byte thisByte) {
        if (fullTransform.getAccordionBytes().contains(thisByte)) {
            return;
        }
        fullTransform.getAccordionBytes().add(thisByte);
        TitledPane titledPane = new TitledPane();
        titledPane.setText(Bytes.byteToRepresentableHex(thisByte));
        titledPane.setId(thisByte.toString());
        ScrollPane scrollPane = new ScrollPane();
        GridPane gridPane = new GridPane();

        gridPane.add(new Label("location  "), 0, 0);
        gridPane.add(new Label("length"), 1, 0);

        boolean wasByte = false;
        int occurrence = 0;
        int runLength = 0;
        for (int i = 0; i < fullTransform.getResult().length(); i++) {
            if (Objects.equals(fullTransform.getResult().getTransformedText().get(i), thisByte) && i != fullTransform.getResult().length() - 1) {
                if (!wasByte) {
                    occurrence++;
                    wasByte = true;
                    Label label = new Label(String.valueOf(i));
                    int finalI = i;
                    label.setOnMousePressed(event -> fullTransform.setyToDisplay(finalI));
                    label.setStyle("fx-background-color: #ddfaff;");
                    gridPane.add(label, 0, occurrence);
                }
                runLength++;
            } else if (Objects.equals(fullTransform.getResult().getTransformedText().get(i), thisByte) && i == fullTransform.getResult().length() - 1) {
                runLength++;
                gridPane.add(new Label(String.valueOf(runLength)), 1, occurrence);
                wasByte = false;
                runLength = 0;
            } else {
                if (wasByte) {
                    gridPane.add(new Label(String.valueOf(runLength)), 1, occurrence);
                }
                wasByte = false;
                runLength = 0;
            }
        }
        scrollPane.setContent(gridPane);
        titledPane.setContent(scrollPane);
        fullTransform.getAccordion().getPanes().add(titledPane);
    }

    public void goToGridLocation(FullTransform fullTransform) {
        /// TODO: this is called a lot but it remakes all labels every time, can it reuse them?
        Label theLabel;
        Label[][] gridLabels = new Label[getGridSize()][getGridSize()];
        fullTransform.getGridPane().getChildren().clear();
        for (int y = 0; y < getGridSize(); y++) {
            inputWrappedString.setOffset(fullTransform.getResult().getTransformRowIndex(y + fullTransform.getyToDisplay()));
            for (int x = 0; x < getGridSize(); x++) {
                String hex;
                Byte b;
                if (x == getGridSize() - 1) {
                    b = inputWrappedString.charAt(inputWrappedString.length());
                } else {
                    b = inputWrappedString.charAt(x + fullTransform.getxToDisplay());
                }
                hex = Bytes.byteToRepresentableHex(b);
                if (hex.length() == 4) {
                    theLabel = new Label(hex.substring(2));
                } else if (hex.length() == 1) {
                    theLabel = new Label((hex + " "));
                } else {
                    theLabel = new Label(hex);
                }
                String thisStyle = "-fx-background-color: #fefefe;";
                //Tooltip t = new Tooltip("x: " + (x + fullTransform.getxToDisplay()) + " y: " + (y + fullTransform.getyToDisplay()));
                if (fullTransform.getHighlightedRowsIndexes() != null && fullTransform.getHighlightedRowsIndexes().contains(y + fullTransform.getyToDisplay())) {
                    int hue = 11 * fullTransform.getHighlightedRowsIndexes().indexOf(y + fullTransform.getyToDisplay());
                    thisStyle = "-fx-background-color: hsb(" + hue + ", 20%, 100%)";
                } else if (x == getGridSize() - 1) {
                    thisStyle = "-fx-background-color: #ddfaff;";
                    //t = new Tooltip("x: " + (fullTransform.getResult().length() - 1) + " y: " + (y + fullTransform.getyToDisplay()));
                } else if (y % 2 == 0) {
                    thisStyle = "-fx-background-color: #f4f4f4;";
                }
                theLabel.setStyle(thisStyle);
                /*Tooltip.install(theLabel, t);
                t.setShowDelay(new Duration(20));*/
                int finalX = x;
                int finalY1 = y;
                theLabel.onMouseEnteredProperty().setValue(mouseEvent -> {
                    if (finalX == getGridSize() - 1) {
                        this.mouseoverLabel.setText("x: " + (fullTransform.getResult().length() - 1) + " y: " + (finalY1 + fullTransform.getyToDisplay()));
                    } else {
                        this.mouseoverLabel.setText("x: " + (finalX + fullTransform.getxToDisplay()) + " y: " + (finalY1 + fullTransform.getyToDisplay()));
                    }
                });
                theLabel.onMouseExitedProperty().setValue(mouseEvent -> this.mouseoverLabel.setText(""));

                theLabel.getStyleClass().add("bwtGridLabel");
                Label finalTheLabel = theLabel;
                int finalY = y;
                theLabel.setOnMouseClicked(event -> {
                    if (event.getButton() == MouseButton.PRIMARY) {
                        class Handler implements EventHandler<MouseEvent> {
                            private final int row;

                            public Handler(int row) {
                                this.row = row;
                            }

                            @Override
                            public void handle(MouseEvent event) {
                                if (fullTransform.getHighlightedRowsIndexes().isEmpty()) {
                                    fullTransform.getHighlightedTitlePane().visibleProperty().set(true);
                                }
                                if (fullTransform.getHighlightedRowsIndexes().contains(row)) {
                                    fullTransform.getHighlightedRowsIndexes().remove(Integer.valueOf(row));
                                    goToGridLocation(fullTransform);
                                    if (fullTransform.getHighlightedRowsIndexes().isEmpty()) {
                                        fullTransform.getHighlightedTitlePane().visibleProperty().set(false);
                                        fullTransform.getHighlightedGridPane().getChildren().clear();
                                    } else {
                                        fullTransform.getHighlightedGridPane().getChildren().clear();
                                        int i = 0;
                                        for (int y : fullTransform.getHighlightedRowsIndexes()) {
                                            addHighlightedRow(fullTransform, y, i);
                                            i++;
                                        }
                                    }
                                } else {
                                    fullTransform.getHighlightedRowsIndexes().add(row);
                                    addHighlightedRow(fullTransform, row, fullTransform.getHighlightedRowsIndexes().size());
                                }
                            }
                        }
                        finalTheLabel.setOnMousePressed(new Handler(finalY + fullTransform.getyToDisplay()));
                    }/* else if (event.getButton() == MouseButton.SECONDARY) {
                        addCharToAccordion(fullTransform, b);
                    }*/
                });
                fullTransform.getGridPane().add(theLabel, x, y);
                gridLabels[x][y] = theLabel;
            }
        }
        fullTransform.setLabels(gridLabels);
    }

    public void changeGridSize(ActionEvent actionEvent) {
        FXMLLoader fxmlLoader = new FXMLLoader(InterfaceController.class.getResource("changeGridSizeDialogue.fxml"));
        Scene scene;
        try {
            scene = new Scene(fxmlLoader.load(), 300, 220);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        Stage stage = new Stage();
        stage.setScene(scene);
        stage.setTitle("Change transform window size");
        stage.initModality(Modality.WINDOW_MODAL);
        stage.initOwner(backBox.getScene().getWindow());
        stage.show();

        ChangeGridSizeDialogueController changeGridSizeDialogueController = fxmlLoader.getController();
        changeGridSizeDialogueController.setStage(stage);
        changeGridSizeDialogueController.setSize(this.maxGridSize);
        changeGridSizeDialogueController.onSubmit(this::onChangeGridSize);
    }

    private Void onChangeGridSize(int size) {
        this.maxGridSize = size;
        this.redrawAllTransforms();

        return null;
    }

    public void showAboutDialogue(ActionEvent actionEvent) {
        FXMLLoader fxmlLoader = new FXMLLoader(InterfaceController.class.getResource("about.fxml"));
        Scene scene;
        try {
            scene = new Scene(fxmlLoader.load(), 380, 100);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        Stage stage = new Stage();
        stage.setScene(scene);
        stage.setTitle("About");
        stage.initModality(Modality.WINDOW_MODAL);
        stage.initOwner(backBox.getScene().getWindow());
        stage.show();
    }

    private static class _HighlightedQueryResultSet {
        private final ArrayList<BWT.QueryableBWT.QueryResult> resultList;
        private final int i;
        private final FullTransform fullTransform;

        public _HighlightedQueryResultSet(ArrayList<BWT.QueryableBWT.QueryResult> resultList, int i,
                                          FullTransform fullTransform) {
            this.resultList = resultList;
            this.i = i;
            this.fullTransform = fullTransform;
        }

        public FullTransform getFullTransform() {
            return fullTransform;
        }

        public int getI() {
            return i;
        }

        public ArrayList<BWT.QueryableBWT.QueryResult> getResultList() {
            return resultList;
        }
    }

    private void addHighlightedRow(FullTransform fullTransform, int finalY, int i) {
        inputWrappedString.setOffset(fullTransform.getResult().getTransformRowIndex(finalY));
        Button button = new Button("⭸");
        Tooltip.install(button, new Tooltip("Go to line"));
        fullTransform.getHighlightedGridPane().add(button, 0, (i), 1, 1);
        Button allButton = new Button("⇲");
        Tooltip.install(allButton, new Tooltip("Go to line all transforms"));
        fullTransform.getHighlightedGridPane().add(allButton, 1, (i), 1, 1);
        Label newLabel = new Label("row " + (finalY));
        fullTransform.getHighlightedGridPane().add(newLabel, 2, (i), 1, 1);
        int hue = (11 * fullTransform.getHighlightedRowsIndexes().indexOf(finalY)) % 23;
        newLabel.setStyle("-fx-background-color: hsb(" + hue + ", 20%, 100%)");
        goToGridLocation(fullTransform);
        button.setOnAction(event -> {
            if (finalY < fullTransform.getResult().length() - getGridSize() + 1) {
                fullTransform.setyToDisplay(finalY);
            } else {
                fullTransform.setyToDisplay(fullTransform.getResult().length() - getGridSize());
            }
            goToGridLocation(fullTransform);
        });
        allButton.setOnAction(event -> {
            inputWrappedString.setOffset(fullTransform.getResult().getTransformRowIndex(finalY));
            Bytes rotatedText = inputWrappedString.getRotatedText();
            int endMarkerIndex = rotatedText.indexOf(inputWrappedString.getEndmarker(), 0);
            Bytes queryString = rotatedText.slice(0, endMarkerIndex + 1);

            FXMLLoader fxmlLoader = new FXMLLoader(InterfaceController.class.getResource("loadingDialogue.fxml"));
            Scene scene;
            try {
                scene = new Scene(fxmlLoader.load(), 600, 130);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle("Searching Transforms");
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(backBox.getScene().getWindow());
            stage.show();

            LoadingDialogueController loadingDialogueController = fxmlLoader.getController();
            Task<ArrayList<_HighlightedQueryResultSet>> task = getThreadedTransformQueryTask(i, queryString, stage);
            loadingDialogueController.setTask(task);
        });
    }

    private Task<ArrayList<_HighlightedQueryResultSet>> getThreadedTransformQueryTask(int i, Bytes queryString, Stage stage) {
        Task<ArrayList<_HighlightedQueryResultSet>> task = new Task<>() {
            @Override
            protected ArrayList<_HighlightedQueryResultSet> call() {
                return threadedTransformQuery(queryString, fullTransforms, seq -> {
                    updateProgress(seq, fullTransforms.size());
                    return null;
                }, i);
            }
        };
        task.setOnSucceeded(e2 -> {
            markTransformsQueries(task.getValue());
            stage.close();
        });
        task.setOnCancelled(e2 -> stage.close());
        return task;
    }

    private ArrayList<_HighlightedQueryResultSet> threadedTransformQuery(Bytes queryString,
                                                                         ArrayList<FullTransform> pendingFullTransforms,
                                                                         Function<Integer, Void> callback,
                                                                         int i) {
        class _transformQueryRunnable implements Runnable, Comparable<_transformQueryRunnable> {
            private final Bytes queryString;
            private final FullTransform fullTransform;
            private final int seq;
            private Future<?> future;
            private ArrayList<BWT.QueryableBWT.QueryResult> resultArrayList = null;

            public _transformQueryRunnable(FullTransform fullTransform, Bytes queryString, int seq) {
                super();
                this.fullTransform = fullTransform;
                this.queryString = queryString;
                this.seq = seq;
            }

            @Override
            public void run() {
                BWT.QueryableBWT query = new BWT.QueryableBWT(this.fullTransform.getResult());
                this.resultArrayList = query.query(queryString, BWT.QueryableBWT.QueryModifier.ReturnRowIndexes);
            }

            public boolean isCompleted() {
                return this.resultArrayList != null;
            }

            public void setFuture(Future<?> future) {
                this.future = future;
            }

            public void futureGet() throws ExecutionException, InterruptedException {
                this.future.get();
            }

            @Override
            public int compareTo(_transformQueryRunnable other) {
                return Integer.compare(this.seq, other.seq);
            }

            public ArrayList<BWT.QueryableBWT.QueryResult> getResultList() {
                return this.resultArrayList;
            }

            public FullTransform getFullTransform() {
                return this.fullTransform;
            }
        }

        /// TODO: use settings to set how many query threads
        PriorityQueue<_transformQueryRunnable> jobs = new PriorityQueue<>();
        int seq = 0;
        for (FullTransform fullTransform1 : pendingFullTransforms) {
            _transformQueryRunnable job = new _transformQueryRunnable(fullTransform1, queryString, seq);
            job.setFuture(this.threadPool.submit(job));
            jobs.add(job);
            seq += 1;
        }

        ArrayList<_HighlightedQueryResultSet> results = new ArrayList<>();
        while (!jobs.isEmpty()) {
            try {
                jobs.peek().futureGet();
            } catch (ExecutionException | InterruptedException e) {
                return null;
            }
            assert jobs.peek() != null;
            if (jobs.peek().isCompleted()) {
                _transformQueryRunnable job = jobs.remove();
                results.add(new _HighlightedQueryResultSet(job.getResultList(), i, job.getFullTransform()));
                callback.apply(job.seq);
            }
        }

        return results;
    }

    private void markTransformsQueries(ArrayList<_HighlightedQueryResultSet> results) {
        for (_HighlightedQueryResultSet result : results) {
            FullTransform fullTransform1 = result.getFullTransform();
            ArrayList<BWT.QueryableBWT.QueryResult> resultArrayList = result.getResultList();
            int i = result.getI();

            if (resultArrayList.get(0).originalIndex > fullTransform1.getResult().length() - getGridSize()) {
                fullTransform1.setyToDisplay(fullTransform1.getResult().length() - getGridSize());
            } else {
                //fullTransform1.setyToDisplay(fullTransform1.getResult().length() - getGridSize());
                fullTransform1.setyToDisplay(resultArrayList.get(0).originalIndex);
            }

            fullTransform1.getHighlightedTitlePane().visibleProperty().set(true);

            fullTransform1.getHighlightedRowsIndexes().add(resultArrayList.get(0).originalIndex);
            addHighlightedRow(fullTransform1, resultArrayList.get(0).originalIndex, i);
            goToGridLocation(fullTransform1);
        }
    }

    public BWT.Result createTransformation(ArrayList<Byte> alphabetOrdering) {
        return BWT.transform(text, alphabetOrdering);//, EnumSet.of(BWT.TransformOptions.Naive));
    }

    public ArrayList<BWT.Result> threadedTransformCreation(ArrayList<ArrayList<Byte>> orderings,
                                                           Function<Integer, Void> callback) throws ExecutionException, InterruptedException {
        class _transformRunnable implements Runnable, Comparable<_transformRunnable> {
            private final Bytes text;
            private final ArrayList<Byte> ordering;
            private BWT.Result result = null;
            private Future<?> future;
            private final int seq;
            private boolean cancelled;

            public _transformRunnable(ArrayList<Byte> ordering, Bytes text, int seq) {
                this.ordering = ordering;
                this.text = text;
                this.seq = seq;
                this.cancelled = false;
            }

            @Override
            public void run() {
                if (this.cancelled) {
                    return;
                }
                this.result = BWT.transform(this.text, this.ordering /*, EnumSet.of(BWT.TransformOptions.Naive)*/);
            }

            public BWT.Result getResult() {
                return this.result;
            }

            public void setFuture(Future<?> future) {
                this.future = future;
            }

            public void futureWait() throws InterruptedException {
                future.wait();
            }

            public void futureGet() throws ExecutionException, InterruptedException {
                future.get();
            }

            public boolean isCompleted() {
                return this.result != null;
            }

            @Override
            public int compareTo(_transformRunnable other) {
                return Integer.compare(this.seq, other.seq);
            }

            public void cancel() {
                this.future.cancel(true);
                this.cancelled = true;
            }
        }

        PriorityQueue<_transformRunnable> jobs = new PriorityQueue<>();
        int seq = 0;
        for (ArrayList<Byte> ordering : orderings) {
            _transformRunnable job = new _transformRunnable(ordering, this.text, seq);
            job.setFuture(this.threadPool.submit(job));
            jobs.add(job);
            seq += 1;
        }

        ArrayList<BWT.Result> results = new ArrayList<>();
        while (!jobs.isEmpty()) {
            try {
                jobs.peek().futureGet();
            } catch (ExecutionException | InterruptedException e) {
                for (_transformRunnable job : jobs) {
                    job.cancel();
                }
                throw e;
            }
            assert jobs.peek() != null;
            if (jobs.peek().isCompleted()) {
                _transformRunnable job = jobs.remove();
                results.add(job.getResult());
                //System.gc();
                if (callback != null) {
                    callback.apply(job.seq);
                }
            }
        }
        System.gc();

        return results;
    }

    public ArrayList<Byte> defaultAlphabetOrdering() {
        ArrayList<Byte> alphabetOrdering = new ArrayList<>();
        for (Byte b : text) {
            if (!alphabetOrdering.contains(b)) {
                alphabetOrdering.add(b);
            }
        }
        alphabetOrdering.sort(Byte::compareTo);
        //System.out.println(Bytes.byteArrayToRepresentableHex(alphabetOrdering));
        return alphabetOrdering;
    }

    public int getGridSize() {
        return Math.min(fullTransforms.get(0).getResult().length(), this.maxGridSize);
    }

    public class WrappedStringDisplay extends WrappedString {
        private final Byte endmarker;

        public WrappedStringDisplay(Bytes text, Byte endmarker) {
            super(text);
            this.endmarker = endmarker;
        }

        public Byte getEndmarker() {
            return endmarker;
        }

        @Override
        public Byte charAt(int index) {
            if (offset + index == this.length()) {
                return endmarker;
            }
            return text.get((offset + index) % (this.length() + (offset + index > this.length() ? 1 : 0)));
        }

        public Bytes getRotatedText() {
            Bytes bytes = new Bytes(text.length() + 1);
            for (int i = 0; i < text.length() + 1; i++) {
                bytes.append(this.charAt(i));
            }
            return bytes;
        }
    }
}
