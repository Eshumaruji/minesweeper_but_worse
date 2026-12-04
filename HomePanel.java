import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;

/**
 * Home screen: background picture, title banner, game mode selector, three difficulty buttons
 * and the saved best Speedrun times.
 */
public class HomePanel extends JPanel{
    private static final String IMAGE_PATH = "images/homepage.png";
    private static final String TITLE_TEXT = "   GAMEMODES   ";
    private static final int CARD_WIDTH = 620;

    private final BufferedImage backgroundImage = loadBackground();
    private BufferedImage scaledBackground;   // cached copy sized for the current panel

    private final Map<Difficulty, McButton> difficultyButtons = new EnumMap<>(Difficulty.class);
    private final JLabel modeDescription = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel bestLabel = new JLabel(" ", SwingConstants.CENTER);
    private GameMode selectedMode = GameMode.CLASSIC;

    /** @param onStart called with the clicked difficulty and the selected mode. */
    public HomePanel(BiConsumer<Difficulty, GameMode> onStart){
        super(new GridBagLayout());
        setPreferredSize(choosePreferredSize());

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 0;
        gc.weightx = 1;
        gc.weighty = 1;
        gc.anchor = GridBagConstraints.SOUTH;
        gc.insets = new Insets(0, 0, 20, 0);
        add(buildMenuCard(onStart), gc);

        updateModeText();
        refreshScores();
    }

    /** Re-reads the saved Speedrun records. Called every time the Home screen is shown. */
    public void refreshScores(){
        bestLabel.setText("Best Speedrun \u2014 "
            + scoreText(Difficulty.BEGINNER) + " | "
            + scoreText(Difficulty.INTERMEDIATE) + " | "
            + scoreText(Difficulty.EXPERT));
    }

    private static String scoreText(Difficulty difficulty){
        long best = HighScores.getBest(difficulty);
        return difficulty.getLabel() + ": " + (best < 0 ? "--" : GameTimerRunnable.format(best));
    }

    // ------------------------------------------------------------------ layout

    private Dimension choosePreferredSize(){
        int baseW = 900, baseH = 640;
        if(backgroundImage != null){
            baseW = backgroundImage.getWidth();
            baseH = backgroundImage.getHeight();
        }
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        double maxW = screen.width * 0.90;
        double maxH = screen.height * 0.85 - 40;
        double scale = Math.min(1.0, Math.min(maxW / baseW, maxH / baseH));
        int w = Math.max(CARD_WIDTH + 80, (int) Math.round(baseW * scale));
        int h = Math.max(560, (int) Math.round(baseH * scale));
        return new Dimension(w, h);
    }

    private JPanel buildMenuCard(BiConsumer<Difficulty, GameMode> onStart){
        JPanel card = new JPanel(){
            @Override
            protected void paintComponent(Graphics g){
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(10, 12, 18, 238));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.setColor(new Color(255, 255, 255, 70));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.dispose();
            }

            @Override
            public Dimension getPreferredSize(){
                Dimension d = super.getPreferredSize();
                return new Dimension(Math.max(d.width, CARD_WIDTH), d.height);
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        card.add(new TitleBanner());
        card.add(Box.createVerticalStrut(16));

        // Game mode selector
        JPanel modeRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        modeRow.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for(GameMode mode : GameMode.values()){
            McToggle toggle = new McToggle(mode.getLabel());
            toggle.setPreferredSize(new Dimension(130, 36));
            toggle.setSelected(mode == selectedMode);
            toggle.addActionListener(e -> {
                selectedMode = mode;
                updateModeText();
            });
            group.add(toggle);
            modeRow.add(toggle);
        }
        modeRow.setAlignmentX(CENTER_ALIGNMENT);
        card.add(modeRow);
        card.add(Box.createVerticalStrut(6));

        modeDescription.setFont(modeDescription.getFont().deriveFont(Font.PLAIN, 13f));
        modeDescription.setForeground(new Color(225, 225, 225));
        modeDescription.setAlignmentX(CENTER_ALIGNMENT);
        card.add(modeDescription);
        card.add(Box.createVerticalStrut(16));

        // Difficulty buttons: clicking one starts the game in the selected mode
        for(Difficulty difficulty : Difficulty.values()){
            McButton button = new McButton("");
            Dimension size = new Dimension(430, 44);
            button.setPreferredSize(size);
            button.setMaximumSize(size);
            button.setAlignmentX(CENTER_ALIGNMENT);
            button.addActionListener(e -> onStart.accept(difficulty, selectedMode));
            difficultyButtons.put(difficulty, button);
            card.add(button);
            card.add(Box.createVerticalStrut(8));
        }

        card.add(Box.createVerticalStrut(4));
        bestLabel.setFont(bestLabel.getFont().deriveFont(Font.BOLD, 12f));
        bestLabel.setForeground(new Color(255, 220, 120));
        bestLabel.setAlignmentX(CENTER_ALIGNMENT);
        card.add(bestLabel);
        return card;
    }

    private void updateModeText(){
        modeDescription.setText(selectedMode.getDescription());
        for(Difficulty difficulty : Difficulty.values()){
            String text = String.format(Locale.ROOT, "%s  (%dx%d, %d mines)",
                difficulty.getLabel(), difficulty.getRows(), difficulty.getCols(), difficulty.getMines());
            if(selectedMode == GameMode.TIMED){
                int seconds = difficulty.getTimeLimitSeconds();
                text += String.format(Locale.ROOT, "  \u2014  %d:%02d limit", seconds / 60, seconds % 60);
            }
            difficultyButtons.get(difficulty).setText(text);
        }
    }

    // -------------------------------------------------------------- background

    private static BufferedImage loadBackground(){
        try{
            File file = new File(IMAGE_PATH);
            if(file.isFile()) return ImageIO.read(file);
            URL url = HomePanel.class.getResource("/" + IMAGE_PATH);
            if(url != null) return ImageIO.read(url);
        } catch(IOException ignored){}
        System.out.println("Image not found: " + IMAGE_PATH + " (using the fallback background)");
        return null;
    }

    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        int w = getWidth(), h = getHeight();
        if(w <= 0 || h <= 0) return;
        if(scaledBackground == null || scaledBackground.getWidth() != w || scaledBackground.getHeight() != h)
            scaledBackground = buildBackground(w, h);
        g.drawImage(scaledBackground, 0, 0, null);
    }

    private BufferedImage buildBackground(int w, int h){
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = result.createGraphics();
        if(backgroundImage != null){
            // scale to fill the panel (keeping the aspect ratio, centered)
            double scale = Math.max((double) w / backgroundImage.getWidth(), (double) h / backgroundImage.getHeight());
            int dw = (int) Math.ceil(backgroundImage.getWidth() * scale);
            int dh = (int) Math.ceil(backgroundImage.getHeight() * scale);
            BufferedImage scaled = scaleSmooth(backgroundImage, dw, dh);
            g2.drawImage(scaled, (w - dw) / 2, (h - dh) / 2, null);
        } else {
            paintFallback(g2, w, h);
        }
        g2.dispose();
        return result;
    }

    /** Downscales in halving steps so large pictures do not turn jagged. */
    private static BufferedImage scaleSmooth(BufferedImage source, int targetW, int targetH){
        BufferedImage current = source;
        int w = source.getWidth(), h = source.getHeight();
        while(w / 2 >= targetW && h / 2 >= targetH){
            w /= 2;
            h /= 2;
            current = drawScaled(current, w, h);
        }
        return drawScaled(current, targetW, targetH);
    }

    private static BufferedImage drawScaled(BufferedImage source, int w, int h){
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(source, 0, 0, w, h, null);
        g2.dispose();
        return out;
    }

    /** Dark dusk gradient with a faint isometric cube pattern, used when the picture is missing. */
    private void paintFallback(Graphics2D g2, int w, int h){
        g2.setPaint(new GradientPaint(0, 0, new Color(14, 16, 28), 0, h, new Color(92, 46, 34)));
        g2.fillRect(0, 0, w, h);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        double r = 38;
        double hw = Math.sqrt(3) / 2.0 * r;
        double hexW = 2 * hw;
        double rowH = 1.5 * r;
        for(int row = -1; row * rowH < h + r; row++){
            for(int col = -1; col * hexW < w + hexW; col++){
                double cx = col * hexW + (Math.floorMod(row, 2) == 1 ? hw : 0);
                double cy = row * rowH;
                Path2D.Double topFace = new Path2D.Double();
                topFace.moveTo(cx - hw, cy - r / 2);
                topFace.lineTo(cx, cy - r);
                topFace.lineTo(cx + hw, cy - r / 2);
                topFace.lineTo(cx, cy);
                topFace.closePath();
                Path2D.Double rightFace = new Path2D.Double();
                rightFace.moveTo(cx, cy);
                rightFace.lineTo(cx + hw, cy - r / 2);
                rightFace.lineTo(cx + hw, cy + r / 2);
                rightFace.lineTo(cx, cy + r);
                rightFace.closePath();
                g2.setColor(new Color(255, 255, 255, 14));
                g2.fill(topFace);
                g2.setColor(new Color(0, 0, 0, 45));
                g2.fill(rightFace);
                g2.setColor(new Color(255, 255, 255, 24));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(topFace);
                g2.draw(rightFace);
                g2.drawLine((int) (cx - hw), (int) (cy - r / 2), (int) cx, (int) cy);
                g2.drawLine((int) cx, (int) cy, (int) cx, (int) (cy + r));
                g2.drawLine((int) (cx - hw), (int) (cy - r / 2), (int) (cx - hw), (int) (cy + r / 2));
                g2.drawLine((int) (cx - hw), (int) (cy + r / 2), (int) cx, (int) (cy + r));
            }
        }
    }

    // ---------------------------------------------------------------- widgets

    /** "HEX MINESWEEPER" on a dark translucent plate with a drop shadow. */
    private static final class TitleBanner extends JComponent{
        TitleBanner(){
            Dimension size = new Dimension(540, 58);
            setPreferredSize(size);
            setMaximumSize(size);
            setAlignmentX(CENTER_ALIGNMENT);
        }

        @Override
        protected void paintComponent(Graphics g){
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(new Color(0, 0, 0, 150));
            g2.fillRoundRect(0, 0, w, h, 14, 14);
            g2.setColor(new Color(255, 214, 90, 120));
            g2.drawRoundRect(0, 0, w - 1, h - 1, 14, 14);

            float size = 36f;
            Font font = new Font(Font.MONOSPACED, Font.BOLD, 36);
            FontMetrics fm = g2.getFontMetrics(font);
            while(fm.stringWidth(TITLE_TEXT) > w - 30 && size > 12f){
                size -= 2f;
                font = font.deriveFont(size);
                fm = g2.getFontMetrics(font);
            }
            g2.setFont(font);
            int tx = (w - fm.stringWidth(TITLE_TEXT)) / 2;
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(new Color(45, 28, 0));
            g2.drawString(TITLE_TEXT, tx + 3, ty + 3);
            g2.setColor(new Color(255, 214, 90));
            g2.drawString(TITLE_TEXT, tx, ty);
            g2.dispose();
        }
    }

    /** Paints a Minecraft-style stone button: black frame, light top-left and dark bottom-right bevel. */
    private static void paintMc(Graphics g, AbstractButton button, boolean accent){
        Graphics2D g2 = (Graphics2D) g.create();
        int w = button.getWidth(), h = button.getHeight();
        ButtonModel model = button.getModel();
        boolean hover = model.isRollover();

        Color base, light, dark;
        if(accent){
            base = new Color(88, 140, 52);
            light = new Color(132, 192, 92);
            dark = new Color(52, 92, 28);
        } else if(hover){
            base = new Color(122, 130, 172);
            light = new Color(170, 178, 224);
            dark = new Color(70, 76, 112);
        } else {
            base = new Color(112, 112, 112);
            light = new Color(172, 172, 172);
            dark = new Color(62, 62, 62);
        }
        if(model.isPressed()) base = base.darker();

        g2.setColor(Color.BLACK);
        g2.fillRect(0, 0, w, h);
        g2.setColor(base);
        g2.fillRect(2, 2, w - 4, h - 4);
        g2.setColor(light);
        g2.fillRect(2, 2, w - 4, 3);
        g2.fillRect(2, 2, 3, h - 4);
        g2.setColor(dark);
        g2.fillRect(2, h - 5, w - 4, 3);
        g2.fillRect(w - 5, 2, 3, h - 4);
        if(hover){
            g2.setColor(Color.WHITE);
            g2.drawRect(0, 0, w - 1, h - 1);
        }

        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(button.getFont());
        FontMetrics fm = g2.getFontMetrics();
        String text = button.getText();
        int tx = (w - fm.stringWidth(text)) / 2;
        int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.setColor(new Color(40, 40, 40));
        g2.drawString(text, tx + 2, ty + 2);
        g2.setColor(hover ? new Color(255, 255, 160) : Color.WHITE);
        g2.drawString(text, tx, ty);
        g2.dispose();
    }

    private static void styleMc(AbstractButton button){
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setFocusable(false);
        button.setOpaque(false);
        button.setRolloverEnabled(true);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 15f));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    private static final class McButton extends JButton{
        McButton(String text){
            super(text);
            styleMc(this);
        }

        @Override
        protected void paintComponent(Graphics g){
            paintMc(g, this, false);
        }
    }

    private static final class McToggle extends JToggleButton{
        McToggle(String text){
            super(text);
            styleMc(this);
        }

        @Override
        protected void paintComponent(Graphics g){
            paintMc(g, this, isSelected());
        }
    }
}
