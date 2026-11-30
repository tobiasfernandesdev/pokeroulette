package br.com.roletakanto.app;

import java.awt.GraphicsEnvironment;
import java.util.Arrays;

import br.com.roletakanto.view.TestePainelMenu;

public final class Main {
  private Main() {}

  public static void main(String[] args) {
    if (Arrays.asList(args).contains("--terminal") || GraphicsEnvironment.isHeadless()) {
      MainTerminal.main(args);
    } else if (Main.class.getResource("/javafx/embed/swing/JFXPanel.class") == null
        && ModuleLayer.boot().findModule("javafx.swing").isEmpty()) {
      System.out.println("Para abrir a edição Swing com vídeo, use mvn -Pprevia-menu javafx:run.");
      MainTerminal.main(args);
    } else {
      TestePainelMenu.main(args);
    }
  }
}
