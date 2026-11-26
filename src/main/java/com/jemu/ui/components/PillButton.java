package com.jemu.ui.components;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.ui.ThemeConfig;
import java.awt.Cursor;
import javax.swing.JButton;

/**
 * Tombol filter kategori berbentuk kapsul ({@code arc: 999}) dengan status aktif/nonaktif.
 */
public class PillButton extends JButton {

    private static final String STYLE_NONAKTIF =
            "arc: 999; background: #FFFFFF; foreground: #63707E; borderColor: #E6EAEE; "
            + "hoverBackground: #F4F6F8; pressedBackground: #EAECEF; borderWidth: 1; "
            + "focusWidth: 0; margin: 6,15,6,15";

    private static final String STYLE_AKTIF =
            "arc: 999; background: #ECF5F2; foreground: #165B49; borderColor: #165B49; "
            + "hoverBackground: #E1EFEA; pressedBackground: #D5E8E1; borderWidth: 1; "
            + "focusWidth: 0; margin: 6,15,6,15";

    private boolean aktifPill;

    public PillButton(String text) {
        this(text, false);
    }

    public PillButton(String text, boolean aktifAwal) {
        super(text);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFocusable(false);
        setAktifPill(aktifAwal);
    }

    public boolean isAktifPill() {
        return aktifPill;
    }

    public final void setAktifPill(boolean aktif) {
        this.aktifPill = aktif;
        setFont(aktif ? ThemeConfig.FONT_BODY_BOLD : ThemeConfig.FONT_BODY);
        putClientProperty(FlatClientProperties.STYLE, aktif ? STYLE_AKTIF : STYLE_NONAKTIF);
        repaint();
    }
}
