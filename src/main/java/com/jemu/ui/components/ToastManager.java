package com.jemu.ui.components;

import com.jemu.ui.ThemeConfig;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import net.miginfocom.swing.MigLayout;

/**
 * Pengelola notifikasi toast ringan melayang di pojok kanan atas {@link JFrame}
 * yang otomatis menghilang setelah 3 detik tanpa mencuri fokus input.
 */
public final class ToastManager {

    public enum Jenis {
        SUKSES,
        PERINGATAN,
        ERROR,
        INFO
    }

    private ToastManager() {
    }

    public static void sukses(Component konteks, String pesan) {
        tampilkan(konteks, pesan, Jenis.SUKSES);
    }

    public static void peringatan(Component konteks, String pesan) {
        tampilkan(konteks, pesan, Jenis.PERINGATAN);
    }

    public static void error(Component konteks, String pesan) {
        tampilkan(konteks, pesan, Jenis.ERROR);
    }

    public static void info(Component konteks, String pesan) {
        tampilkan(konteks, pesan, Jenis.INFO);
    }

    public static void tampilkan(Component konteks, String pesan, Jenis jenis) {
        if (pesan == null || pesan.isBlank()) {
            return;
        }
        Runnable task = () -> {
            JFrame frame = cariFrameInduk(konteks);
            if (frame == null) {
                return;
            }
            JLayeredPane layeredPane = frame.getLayeredPane();

            // Hapus toast sebelumnya jika masih tampil agar tidak bertumpuk berantakan
            for (Component comp : layeredPane.getComponentsInLayer(JLayeredPane.POPUP_LAYER)) {
                if (comp instanceof ToastPanel) {
                    layeredPane.remove(comp);
                }
            }

            ToastPanel toast = new ToastPanel(pesan, jenis);
            Dimension pref = toast.getPreferredSize();
            int w = Math.min(Math.max(260, pref.width), Math.max(300, layeredPane.getWidth() - 48));
            int h = Math.max(44, pref.height);
            int x = Math.max(16, layeredPane.getWidth() - w - 24);
            int y = 20;

            toast.setBounds(x, y, w, h);
            layeredPane.add(toast, JLayeredPane.POPUP_LAYER);
            layeredPane.revalidate();
            layeredPane.repaint(x - 4, y - 4, w + 8, h + 8);

            Timer timer = new Timer(3000, e -> {
                layeredPane.remove(toast);
                layeredPane.revalidate();
                layeredPane.repaint(x - 4, y - 4, w + 8, h + 8);
            });
            timer.setRepeats(false);
            timer.start();
        };

        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    private static JFrame cariFrameInduk(Component konteks) {
        if (konteks instanceof JFrame jf) {
            return jf;
        }
        if (konteks != null) {
            Window win = SwingUtilities.getWindowAncestor(konteks);
            if (win instanceof JFrame jf) {
                return jf;
            }
            if (win != null && win.getOwner() instanceof JFrame ownerFrame) {
                return ownerFrame;
            }
        }
        for (Window w : Window.getWindows()) {
            if (w instanceof JFrame jf && jf.isShowing()) {
                return jf;
            }
        }
        return null;
    }

    private static final class ToastPanel extends JPanel {

        private final Color accent;
        private final Color bg;
        private final Color border;

        private ToastPanel(String pesan, Jenis jenis) {
            super(new MigLayout("insets 10 14 10 16, gap 10, aligny center"));
            setOpaque(false);

            String simbol;
            switch (jenis) {
                case SUKSES -> {
                    accent = ThemeConfig.SUCCESS;
                    bg = ThemeConfig.SURFACE;
                    border = ThemeConfig.SUCCESS_BORDER;
                    simbol = "✓";
                }
                case PERINGATAN -> {
                    accent = ThemeConfig.WARNING;
                    bg = ThemeConfig.WARNING_BG;
                    border = ThemeConfig.WARNING_BORDER;
                    simbol = "!";
                }
                case ERROR -> {
                    accent = ThemeConfig.DANGER;
                    bg = ThemeConfig.DANGER_BG;
                    border = ThemeConfig.DANGER_BORDER;
                    simbol = "✕";
                }
                default -> {
                    accent = ThemeConfig.PRIMARY;
                    bg = ThemeConfig.MINT_TINT;
                    border = ThemeConfig.MINT_BORDER;
                    simbol = "•";
                }
            }

            JLabel lblIcon = new JLabel(simbol);
            lblIcon.setFont(ThemeConfig.FONT_BODY_BOLD);
            lblIcon.setForeground(accent);

            JLabel lblPesan = new JLabel(pesan);
            lblPesan.setFont(ThemeConfig.FONT_BODY_BOLD);
            lblPesan.setForeground(ThemeConfig.TEXT_PRIMARY);

            add(lblIcon);
            add(lblPesan, "growx");
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            float w = getWidth() - 2f;
            float h = getHeight() - 2f;

            // Bayangan halus tipis
            g2.setColor(new Color(24, 32, 38, 18));
            g2.fill(new RoundRectangle2D.Float(1.5f, 2.5f, w, h, 12f, 12f));

            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Float(0.5f, 0.5f, w, h, 12f, 12f));

            g2.setColor(accent);
            g2.fill(new RoundRectangle2D.Float(0.5f, 0.5f, 4.5f, h, 4f, 4f));

            g2.setColor(border);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w, h, 12f, 12f));

            g2.dispose();
            super.paintComponent(g);
        }
    }
}
