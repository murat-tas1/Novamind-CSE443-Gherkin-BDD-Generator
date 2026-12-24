package edu.cse443.gherkingen.ui;

import java.io.File;
import java.nio.file.Path;
import java.util.Optional;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/** Asks where to write files (UC-7). The system dialog confirms before replacing an existing file. */
final class ExportDialog {

    private ExportDialog() {
    }

    static Optional<Path> chooseFile(Window owner, String lastFolder, String fileName, String type, String extension) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export " + type);
        chooser.setInitialFileName(fileName);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(type + " (*" + extension + ")", "*" + extension));
        File folder = new File(lastFolder);
        if (folder.isDirectory()) {
            chooser.setInitialDirectory(folder);
        }
        return Optional.ofNullable(chooser.showSaveDialog(owner)).map(File::toPath);
    }

    static Optional<Path> chooseFolder(Window owner, String lastFolder) {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Export all features to a folder");
        File folder = new File(lastFolder);
        if (folder.isDirectory()) {
            chooser.setInitialDirectory(folder);
        }
        return Optional.ofNullable(chooser.showDialog(owner)).map(File::toPath);
    }
}
