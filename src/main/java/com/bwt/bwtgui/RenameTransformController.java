package com.bwt.bwtgui;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.TextInputControl;
import javafx.stage.Stage;

import java.util.function.Function;

public class RenameTransformController {
    @FXML
    TextInputControl transform_rename;

    private FullTransform transform;
    private Stage stage;
    private Function<FullTransform, Void> callback;

    public void setTransform(FullTransform fullTransform) {
        this.transform = fullTransform;
        this.transform_rename.setText(fullTransform.getName());
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    public void onRename(Function<FullTransform, Void> callback) {
        this.callback = callback;
    }

    public void cancelRename(ActionEvent actionEvent) {
        this.stage.close();
    }

    public void okRename(ActionEvent actionEvent) {
        String newName = transform_rename.getText();
        if (!newName.isEmpty()) {
            transform.setName(newName);
        }
        this.stage.close();
        this.callback.apply(this.transform);
    }
}
