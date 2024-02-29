package com.bwt.bwtgui;

import BWT.BWT;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;

public class FullTransform {
    private TitledPane titledPane;
    private GridPane gridPane;
    private BWT.Result result;
    private VBox vBox;
    private Label[][] labels;
    private Button gotoXY;

    private int xToDisplay;
    private int yToDisplay;

    private Button alphabetLabel;
    private Label endMarkerLabel;
    private Label originalSizeLabel;
    private Label rLESizeLabel;
    private Label runsLabel;

    private GridPane buttonsGrid;

    private ArrayList<Integer> highlightedRowsIndexes = new ArrayList<>();
    private GridPane highlightedGridPane;
    private ScrollPane scrollPane;
    private VBox highlightedvBox;
    private TitledPane highlightedTitlePane;

    private Accordion accordion;
    private ArrayList<Byte> accordionBytes;

    private String transformName;
    private Label originalTextRowLabel;

    public FullTransform() {
        xToDisplay = 0;
        yToDisplay = 0;
        accordionBytes = new ArrayList<>();
    }

    public ArrayList<Byte> getOrder(){
        return this.getResult().getOrdering().getTotalOrdering();
    }

    public ArrayList<Byte> getOrderWithoutEndmarker(){
        ArrayList<Byte> order = new ArrayList<>(this.getOrder());
        order.remove(this.getResult().getEndMarker());
        return order;
    }

    public TitledPane getTitledPane() {
        return titledPane;
    }

    public void setTitledPane(TitledPane titledPane) {
        this.titledPane = titledPane;
    }

    public GridPane getGridPane() {
        return gridPane;
    }

    public void setGridPane(GridPane gridPane) {
        this.gridPane = gridPane;
    }

    public BWT.Result getResult() {
        return result;
    }

    public void setResult(BWT.Result result) {
        this.result = result;
    }

    public VBox getvBox() {
        return vBox;
    }

    public void setvBox(VBox vBox) {
        this.vBox = vBox;
    }

    public Label[][] getLabels() {
        return labels;
    }

    public void setLabels(Label[][] labels) {
        this.labels = labels;
    }

    public Button getAlphabetLabel() {
        return alphabetLabel;
    }

    public void setAlphabetLabel(Button alphabetLabel) {
        this.alphabetLabel = alphabetLabel;
    }

    public Label getEndMarkerLabel() {
        return endMarkerLabel;
    }

    public void setEndMarkerLabel(Label endMarkerLabel) {
        this.endMarkerLabel = endMarkerLabel;
    }

    public Label getOriginalSizeLabel() {
        return originalSizeLabel;
    }

    public void setOriginalSizeLabel(Label originalSizeLabel) {
        this.originalSizeLabel = originalSizeLabel;
    }

    public Label getRLESizeLabel() {
        return rLESizeLabel;
    }

    public void setRLESizeLabel(Label rLESizeLabel) {
        this.rLESizeLabel = rLESizeLabel;
    }

    public Label getRunsLabel() {
        return runsLabel;
    }

    public void setRunsLabel(Label runsLabel) {
        this.runsLabel = runsLabel;
    }

    public Button getGotoXY() {
        return gotoXY;
    }

    public void setGotoXY(Button gotoXY) {
        this.gotoXY = gotoXY;
    }

    public int getxToDisplay() {
        return xToDisplay;
    }

    public void setxToDisplay(int xToDisplay) {
        this.xToDisplay = xToDisplay;
    }

    public int getyToDisplay() {
        return yToDisplay;
    }

    public void setyToDisplay(int yToDisplay) {
        this.yToDisplay = yToDisplay;
    }

    public GridPane getButtonsGrid() {
        return buttonsGrid;
    }

    public void setButtonsGrid(GridPane buttonsGrid) {
        this.buttonsGrid = buttonsGrid;
    }

    public ArrayList<Integer> getHighlightedRowsIndexes() {
        return highlightedRowsIndexes;
    }

    public void setHighlightedRowsIndexes(ArrayList<Integer> highlightedRowsIndexes) {
        this.highlightedRowsIndexes = highlightedRowsIndexes;
    }

    public GridPane getHighlightedGridPane() {
        return highlightedGridPane;
    }

    public void setHighlightedGridPane(GridPane highlightedGridPane) {
        this.highlightedGridPane = highlightedGridPane;
    }

    public ScrollPane getScrollPane() {
        return scrollPane;
    }

    public void setScrollPane(ScrollPane scrollPane) {
        this.scrollPane = scrollPane;
    }

    public VBox getHighlightedvBox() {
        return highlightedvBox;
    }

    public void setHighlightedvBox(VBox highlightedvBox) {
        this.highlightedvBox = highlightedvBox;
    }

    public TitledPane getHighlightedTitlePane() {
        return highlightedTitlePane;
    }

    public void setHighlightedTitlePane(TitledPane highlightedTitlePane) {
        this.highlightedTitlePane = highlightedTitlePane;
    }

    public Accordion getAccordion() {
        return accordion;
    }

    public void setAccordion(Accordion accordion) {
        this.accordion = accordion;
    }

    public ArrayList<Byte> getAccordionBytes() {
        return accordionBytes;
    }

    public void setAccordionBytes(ArrayList<Byte> accordionBytes) {
        this.accordionBytes = accordionBytes;
    }

    public String getName() {
        return this.transformName;
    }

    public void setName(String name) {
        this.transformName = name;
    }

    public void setOriginalTextRowLabel(Label label) {
        this.originalTextRowLabel = label;
    }

    public Label getOriginalTextRowLabel() {
        return this.originalTextRowLabel;
    }
}
