package com.jemu.ui.components;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.ui.ThemeConfig;
import java.awt.Cursor;
import java.awt.Dimension;
import javax.swing.JButton;

/**
 * Tombol aksi destruktif / peringatan berwarna merah semantik ({@code #DC2626}).
 */
public class DangerButton extends JButton {

    private static final String STYLE_SOFT =
            "arc: 11; background: #FEF2F2; foreground: #DC2626; borderColor: #FECACA; "
            + "hoverBackground: #FEE2E2; pressedBackground: #FECACA; "
            + "borderWidth: 1; focusWidth: 0; margin: 8,16,8,16";

    private static final String STYLE_SOLID =
            "arc: 11; background: #DC2626; foreground: #FFFFFF; "
            + "hoverBackground: #B91C1C; pressedBackground: #991B1B; "
            + "borderWidth: 0; focusWidth: 0; margin: 8,16,8,16";

    public DangerButton(String text) {
        this(text, false);
    }

    public DangerButton(String text, boolean solid) {
        super(text);
        setFont(ThemeConfig.FONT_BODY_BOLD);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFocusable(false);
        putClientProperty(FlatClientProperties.STYLE, solid ? STYLE_SOLID : STYLE_SOFT);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width, Math.max(40, d.height));
    }
}
