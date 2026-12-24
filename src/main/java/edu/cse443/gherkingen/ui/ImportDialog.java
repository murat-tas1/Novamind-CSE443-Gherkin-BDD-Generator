package edu.cse443.gherkingen.ui;

import java.io.File;
import java.nio.file.Path;
import java.util.Optional;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/** Asks for the text file of a requirement collection (UC-2). */
final class ImportDialog {

    private ImportDialog() {
    }

    static Optional<Path> choose(Window owner, String lastFolder) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import requirements");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text files (*.txt)", "*.txt"));
        File folder = new File(lastFolder);
        if (folder.isDirectory()) {
            chooser.setInitialDirectory(folder);
        }
        return Optional.ofNullable(chooser.showOpenDialog(owner)).map(File::toPath);
    }
}
