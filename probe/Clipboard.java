import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;

/** Owns the isolated X11 selection while one command is pasted into Minecraft. */
public final class Clipboard {
    public static void main(String[] args) throws Exception {
        Toolkit.getDefaultToolkit();
        StringSelection text = new StringSelection(args[0]);
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(text, text);
        Thread.sleep(30000);
    }
}
