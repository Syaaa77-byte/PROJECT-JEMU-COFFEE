package com.jemu.ui;

import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.util.Set;
import javax.swing.UIManager;

/**
 * Konfigurasi terpusat Design System jemu COFFEE (palet warna, tipografi, dan properti FlatLaf).
 */
public final class ThemeConfig {

    // Palet Utama jemu COFFEE (foodiv + Tave + Aromate)
    public static final Color CANVAS_BG = new Color(0xF7, 0xF8, 0xF9);       // #F7F8F9
    public static final Color SURFACE = new Color(0xFF, 0xFF, 0xFF);         // #FFFFFF
    public static final Color SOFT_PEDESTAL = new Color(0xF4, 0xF6, 0xF8);   // #F4F6F8
    public static final Color BORDER = new Color(0xE6, 0xEA, 0xEE);          // #E6EAEE
    public static final Color DIVIDER = new Color(0xEE, 0xF1, 0xF4);         // #EEF1F4

    // Aksen Emerald & Mint
    public static final Color PRIMARY = new Color(0x16, 0x5B, 0x49);         // #165B49
    public static final Color PRIMARY_HOVER = new Color(0x11, 0x48, 0x39);   // #114839
    public static final Color EMERALD_PROFIT = new Color(0x10, 0xB9, 0x81);  // #10B981
    public static final Color MINT_TINT = new Color(0xEC, 0xF5, 0xF2);       // #ECF5F2
    public static final Color MINT_BORDER = new Color(0xCF, 0xE4, 0xDC);     // #CFE4DC

    // Tipografi Warna
    public static final Color TEXT_PRIMARY = new Color(0x18, 0x20, 0x26);    // #182026
    public static final Color TEXT_SECONDARY = new Color(0x63, 0x70, 0x7E);  // #63707E
    public static final Color TEXT_MUTED = new Color(0x8E, 0x9A, 0xA6);      // #8E9AA6

    // Semantik Status
    public static final Color SUCCESS = new Color(0x15, 0x80, 0x3D);         // #15803D
    public static final Color SUCCESS_BG = new Color(0xEC, 0xFD, 0xF3);      // #ECFDF3
    public static final Color SUCCESS_BORDER = new Color(0xBB, 0xF7, 0xD0);  // #BBF7D0

    public static final Color WARNING = new Color(0xB4, 0x53, 0x09);         // #B45309
    public static final Color WARNING_BG = new Color(0xFE, 0xF3, 0xC7);      // #FEF3C7
    public static final Color WARNING_BORDER = new Color(0xFD, 0xE6, 0x8A);  // #FDE68A

    public static final Color DANGER = new Color(0xDC, 0x26, 0x26);          // #DC2626
    public static final Color DANGER_BG = new Color(0xFE, 0xF2, 0xF2);       // #FEF2F2
    public static final Color DANGER_BORDER = new Color(0xFE, 0xCA, 0xCA);   // #FECACA

    // Keluarga Font
    public static final String FONT_FAMILY = pilihFontUtama();

    public static final Font FONT_TITLE = new Font(FONT_FAMILY, Font.BOLD, 22);
    public static final Font FONT_SECTION = new Font(FONT_FAMILY, Font.BOLD, 15);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_CAPTION = new Font(FONT_FAMILY, Font.PLAIN, 12).deriveFont(11.5f);
    public static final Font FONT_CAPTION_BOLD = new Font(FONT_FAMILY, Font.BOLD, 12).deriveFont(11.5f);
    public static final Font FONT_KPI = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font FONT_MONO = new Font(Font.MONOSPACED, Font.PLAIN, 12);

    // String Style Reusable untuk FlatClientProperties.STYLE
    public static final String INPUT_STYLE =
            "arc: 10; background: #F4F6F8; borderColor: #E6EAEE; focusedBorderColor: #165B49; "
            + "focusWidth: 1; focusColor: #ECF5F2; foreground: #182026; placeholderForeground: #8E9AA6; "
            + "margin: 8,12,8,12";

    public static final String COMBO_STYLE =
            "arc: 10; background: #F4F6F8; borderColor: #E6EAEE; focusedBorderColor: #165B49; "
            + "focusWidth: 1; buttonBackground: #F4F6F8; foreground: #182026; padding: 6,10,6,10";

    private ThemeConfig() {
    }

    /**
     * Mengaktifkan FlatLightLaf beserta kustomisasi global jemu COFFEE.
     */
    public static void setup() {
        FlatLightLaf.setup();

        UIManager.put("defaultFont", FONT_BODY);
        UIManager.put("Panel.background", CANVAS_BG);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);

        UIManager.put("Component.accentColor", PRIMARY);
        UIManager.put("Component.focusColor", MINT_TINT);
        UIManager.put("Component.focusedBorderColor", PRIMARY);
        UIManager.put("Component.borderColor", BORDER);
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 10);

        UIManager.put("ScrollBar.width", 9);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.trackArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.track", CANVAS_BG);
        UIManager.put("ScrollBar.thumb", new Color(0xD0, 0xD7, 0xDE));

        UIManager.put("Table.background", SURFACE);
        UIManager.put("Table.foreground", TEXT_PRIMARY);
        UIManager.put("Table.selectionBackground", MINT_TINT);
        UIManager.put("Table.selectionForeground", TEXT_PRIMARY);
        UIManager.put("Table.gridColor", DIVIDER);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 1));
        UIManager.put("Table.cellNoFocusBorder", new Insets(0, 12, 0, 12));
        UIManager.put("Table.focusCellHighlightBorder", new Insets(0, 12, 0, 12));

        UIManager.put("TableHeader.background", new Color(0xFA, 0xFB, 0xFC));
        UIManager.put("TableHeader.foreground", TEXT_SECONDARY);
        UIManager.put("TableHeader.font", FONT_CAPTION_BOLD);
        UIManager.put("TableHeader.height", 40);
        UIManager.put("TableHeader.bottomSeparatorColor", BORDER);
        UIManager.put("TableHeader.separatorColor", new Color(0, 0, 0, 0));
    }

    private static String pilihFontUtama() {
        try {
            Set<String> tersedia = Set.of(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            if (tersedia.contains("Segoe UI")) {
                return "Segoe UI";
            }
        } catch (RuntimeException ignored) {
            // Gunakan SansSerif apabila headless
        }
        return Font.SANS_SERIF;
    }
}
