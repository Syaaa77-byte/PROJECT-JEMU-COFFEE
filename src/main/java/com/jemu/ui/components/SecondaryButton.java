package com.jemu.ui.components;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.ui.ThemeConfig;
import java.awt.Cursor;
import java.awt.Dimension;
import javax.swing.JButton;

/**
 * Tombol aksi sekunder permukaan putih ({@code #FFFFFF}) dengan border halus {@code #E6EAEE}.
 */
public class SecondaryButton extends JButton {

    private static final String STYLE =
            "arc: 11; background: #FFFFFF; foreground: #182026; borderColor: #E6EAEE; "
            + "hoverBackground: #F4F6F8; pressedBackground: #E8ECEF; "
            + "borderWidth: 1; focusWidth: 0; margin: 8,16,8,16";

    public SecondaryButton(String text) {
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
