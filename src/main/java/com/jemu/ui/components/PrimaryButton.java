package com.jemu.ui.components;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.ui.ThemeConfig;
import java.awt.Cursor;
import java.awt.Dimension;
import javax.swing.JButton;

/**
 * Tombol aksi utama jemu COFFEE berwarna Deep Emerald ({@code #165B49}) dengan hover {@code #114839}.
 */
public class PrimaryButton extends JButton {

    private static final String STYLE =
            "arc: 11; background: #165B49; foreground: #FFFFFF; "
            + "hoverBackground: #114839; pressedBackground: #0D3A2E; "
            + "disabledBackground: #B8C4C0; disabledText: #F7F8F9; "
            + "borderWidth: 0; focusWidth: 0; margin: 8,18,8,18";

    public PrimaryButton(String text) {
        super(text);
        setFont(ThemeConfig.FONT_BODY_BOLD);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFocusable(false);
        putClientProperty(FlatClientProperties.STYLE, STYLE);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width, Math.max(41, d.height));
    }
}
