package com.bwt.bwtgui;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.util.List;
import java.util.function.Function;

public class LoadFastaController {
    @FXML
    ComboBox<String> sequenceComboBox;
    @FXML
    Label filenameLabel;

    private Stage stage;
    private Function<String, Void> callback;
    private List<String> values;

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    public void onSubmit(Function<String, Void> callback) {
        this.callback = callback;
    }

    public void setSequenceNames(List<String> sequenceNames) {
        sequenceComboBox.getItems().addAll(sequenceNames);
        sequenceComboBox.getSelectionModel().selectFirst();
    }

    public void setSequenceValues(List<String> values) {
        this.values = values;
    }

    public void cancelAction(ActionEvent actionEvent) {
        this.stage.close();
    }

    public void submitAction(ActionEvent actionEvent) {
        this.stage.close();
        this.callback.apply(this.values.get(this.sequenceComboBox.getSelectionModel().getSelectedIndex()));
    }

    public void setFilename(String name) {
        filenameLabel.setText(name);
    }
}
