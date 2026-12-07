import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Item;
import javax.microedition.lcdui.StringItem;
import javax.microedition.lcdui.TextField;
import javax.microedition.midlet.MIDlet;

/** Interactive MIDlet for checking J2MEX bitmap-font glyphs and bold style. */
public final class FontAtlasTestMIDlet extends MIDlet implements CommandListener {
    private static final String DEFAULT_TEXT =
            "Tìm kiếm, tính năng, đĩa, nghĩa tình.\n"
            + "NGHĨA TÌNH; người gửi gió, ghế.\n"
            + "đ Đ ĩ Ĩ í g\n"
            + "ắ ằ ẵ ẳ ặ ậ ệ ễ ộ ợ";

    private final Command exitCommand = new Command("Thoát", Command.EXIT, 4);
    private Display display;
    private Form editor;
    private TextField editorField;
    private PreviewCanvas preview;

    protected void startApp() {
        if (display == null) {
            display = Display.getDisplay(this);
            editorField = new TextField("Văn bản", DEFAULT_TEXT, 2048, TextField.ANY);
            StringItem showButton = new StringItem("", "Hiển thị", Item.BUTTON);
            showButton.setDefaultCommand(new Command("Hiển thị", Command.ITEM, 1));
            showButton.setItemCommandListener((command, item) -> showEditorText());
            editor = new Form("Nhập chữ để thử font",
                    new Item[]{editorField, showButton});
            preview = new PreviewCanvas();
        }
        display.setCurrent(preview);
        preview.repaint();
    }

    protected void pauseApp() { }

    protected void destroyApp(boolean unconditional) { }

    public void commandAction(Command command, Displayable screen) {
        if (screen != preview) return;
        if (command == preview.editCommand) {
            editorField.setString(preview.getText());
            display.setCurrent(editor);
        } else if (command == preview.boldCommand) {
            preview.setBold(true);
        } else if (command == preview.normalCommand) {
            preview.setBold(false);
        } else if (command == exitCommand) {
            notifyDestroyed();
        }
    }

    private void showEditorText() {
        String value = editorField.getString();
        System.out.println("[font-atlas-test] show chars="
                + value.length() + " hash=" + value.hashCode());
        preview.setText(value);
        display.setCurrent(preview);
        preview.repaint();
    }

    private final class PreviewCanvas extends Canvas {
        private final Command editCommand = new Command("Nhập chữ", Command.SCREEN, 1);
        private final Command boldCommand = new Command("Đậm", Command.SCREEN, 2);
        private final Command normalCommand = new Command("Không đậm", Command.SCREEN, 3);
        private String text = DEFAULT_TEXT;
        private boolean bold;
        private int scrollLines;

        PreviewCanvas() {
            addCommand(editCommand);
            addCommand(boldCommand);
            addCommand(normalCommand);
            addCommand(exitCommand);
            setCommandListener(FontAtlasTestMIDlet.this);
        }

        String getText() {
            return text;
        }

        void setText(String value) {
            text = value == null ? "" : value;
            scrollLines = 0;
            repaint();
        }

        void setBold(boolean value) {
            bold = value;
            repaint();
        }

        public void keyPressed(int keyCode) {
            int action = getGameAction(keyCode);
            if (action == UP) {
                scrollLines = Math.max(0, scrollLines - 1);
                repaint();
            } else if (action == DOWN) {
                scrollLines++;
                repaint();
            }
        }

        protected void paint(Graphics graphics) {
            graphics.setColor(0x101820);
            graphics.fillRect(0, 0, getWidth(), getHeight());
            graphics.setColor(0xffffff);

            Font font = Font.getFont(Font.FACE_SYSTEM,
                    bold ? Font.STYLE_BOLD : Font.STYLE_PLAIN, Font.SIZE_MEDIUM);
            graphics.setFont(font);

            int headerBaseline = font.getBaselinePosition() + 6;
            graphics.drawString(bold ? "Đậm" : "Không đậm",
                    8, headerBaseline, Graphics.BASELINE | Graphics.LEFT);

            int lineHeight = font.getHeight() + 2;
            int firstBaseline = headerBaseline + lineHeight + 2
                    - scrollLines * lineHeight;
            drawWrappedText(graphics, font, firstBaseline, lineHeight);
        }

        private void drawWrappedText(Graphics graphics, Font font,
                int firstBaseline, int lineHeight) {
            int left = 8;
            int maxWidth = Math.max(1, getWidth() - left * 2);
            int baseline = firstBaseline;
            StringBuffer line = new StringBuffer();

            for (int index = 0; index < text.length() && baseline <= getHeight(); index++) {
                char character = text.charAt(index);
                if (character == '\r') continue;
                if (character == '\n') {
                    drawLine(graphics, line, left, baseline, font);
                    line.setLength(0);
                    baseline += lineHeight;
                    continue;
                }

                if (line.length() > 0
                        && font.stringWidth(line.toString() + character) > maxWidth) {
                    drawLine(graphics, line, left, baseline, font);
                    line.setLength(0);
                    baseline += lineHeight;
                    if (baseline > getHeight()) break;
                }
                line.append(character);
            }

            if (line.length() > 0 && baseline <= getHeight()) {
                drawLine(graphics, line, left, baseline, font);
            }
        }

        private void drawLine(Graphics graphics, StringBuffer line,
                int left, int baseline, Font font) {
            if (baseline + font.getHeight() < 0) return;
            graphics.drawString(line.toString(),
                    left, baseline, Graphics.BASELINE | Graphics.LEFT);
        }
    }
}
