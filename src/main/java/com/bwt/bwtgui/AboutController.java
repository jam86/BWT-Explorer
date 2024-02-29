package com.bwt.bwtgui;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Hyperlink;

public class AboutController {
    @FXML
    Hyperlink hyperlink;

    @FXML
    void onGithubHyperlinkAction(ActionEvent action) {
        Application.getInstance().getHostServices().showDocument(hyperlink.getText());
    }
}
