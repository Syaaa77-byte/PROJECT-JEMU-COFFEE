package com.jemu.ui.kasir;

import com.jemu.AplikasiKafe;
import com.jemu.domain.Struk;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.PrimaryButton;
import com.jemu.ui.components.SecondaryButton;
import com.jemu.ui.components.StatusBadge;
import com.jemu.ui.components.ToastManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import net.miginfocom.swing.MigLayout;

/**
 * Dialog pratinjau kertas struk kasir berwarna putih hangat ({@code #FFFDF9}) ber-border dashed,
 * font {@code Monospaced} dari {@link Struk#buatTeks()}, serta dukungan cetak fisik & Save as PDF.
 */
public class PratinjauStrukDialog extends JDialog {

    private static final Color PAPER_BG = new Color(0xFF, 0xFD, 0xF9);

    public PratinjauStrukDialog(AplikasiKafe aplikasi, Struk struk, boolean modeCetakUlang) {
        super(aplikasi, "Pratinjau Struk — " + struk.getTransaksi().getIdTransaksi(), true);
        setLayout(new MigLayout("insets 22 24 20 24, fill, wrap 1, gapy 12, hidemode 3", "[420!,grow,fill]", "[][][grow,fill][]"));
        getContentPane().setBackground(ThemeConfig.SURFACE);

        JPanel head = new JPanel(new MigLayout("insets 0, fillx, aligny center", "[grow][]"));
        head.setOpaque(false);
        JLabel lblJudul = new JLabel("Struk Transaksi jemu COFFEE");
        lblJudul.setFont(ThemeConfig.FONT_SECTION);
        head.add(lblJudul);
        if (modeCetakUlang) {
            head.add(new StatusBadge("Cetak Ulang", StatusBadge.Tipe.MINT));
        }

        JLabel lblInfoReprint = new JLabel("Mode Cetak Ulang — Tidak Menambah Omzet");
        lblInfoReprint.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lblInfoReprint.setForeground(ThemeConfig.PRIMARY);
        lblInfoReprint.setVisible(modeCetakUlang);

        // Panel kertas struk #FFFDF9 dengan border putus-putus (dashed)
        KertasStrukPanel panelKertas = new KertasStrukPanel();
        panelKertas.setLayout(new MigLayout("insets 16 18 16 18, fill", "[grow,fill]", "[grow,fill]"));

        JTextArea areaStruk = new JTextArea(struk.buatTeks());
        areaStruk.setEditable(false);
        areaStruk.setFont(ThemeConfig.FONT_MONO);
        areaStruk.setBackground(PAPER_BG);
        areaStruk.setForeground(ThemeConfig.TEXT_PRIMARY);
        areaStruk.setCaretPosition(0);
        areaStruk.setBorder(BorderFactory.createEmptyBorder());

        JScrollPane scroll = new JScrollPane(areaStruk);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(PAPER_BG);
        panelKertas.add(scroll, "grow");

        JPanel footer = new JPanel(new MigLayout("insets 4 0 0 0, gap 10, fillx", "push[][]"));
        footer.setOpaque(false);

        SecondaryButton btnTutup = new SecondaryButton("Tutup");
        btnTutup.addActionListener(e -> dispose());

        PrimaryButton btnCetak = new PrimaryButton("Cetak / Simpan PDF");
        btnCetak.addActionListener(e -> {
            try {
                if (struk.cetak()) {
                    ToastManager.sukses(aplikasi, "Struk berhasil dikirim ke antrean cetak / PDF.");
                }
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Mencetak Struk", JOptionPane.ERROR_MESSAGE);
            }
        });

        footer.add(btnTutup, "h 40!");
        footer.add(btnCetak, "h 40!");

        add(head, "growx");
        add(lblInfoReprint, "growx");
        add(panelKertas, "h 380!, grow");
        add(footer, "growx");

        pack();
        setLocationRelativeTo(aplikasi);
    }

    private static final class KertasStrukPanel extends JPanel {

        private KertasStrukPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            float w = getWidth() - 2f;
            float h = getHeight() - 2f;
            g2.setColor(PAPER_BG);
            g2.fill(new RoundRectangle2D.Float(1f, 1f, w, h, 10f, 10f));

            g2.setColor(new Color(0xCB, 0xD5, 0xE1));
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[] {5f, 4f}, 0f));
            g2.draw(new RoundRectangle2D.Float(1f, 1f, w, h, 10f, 10f));

            g2.dispose();
            super.paintComponent(g);
        }
    }
}
