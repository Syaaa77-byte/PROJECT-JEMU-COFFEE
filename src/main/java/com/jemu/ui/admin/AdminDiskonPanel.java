package com.jemu.ui.admin;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.AplikasiKafe;
import com.jemu.domain.Diskon;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.PrimaryButton;
import com.jemu.ui.components.RoundedCard;
import com.jemu.ui.components.SecondaryButton;
import com.jemu.ui.components.StatusBadge;
import com.jemu.ui.components.ToastManager;
import com.jemu.util.FormatUtil;
import java.awt.Component;
import java.awt.Cursor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import net.miginfocom.swing.MigLayout;

/**
 * Modul Kelola Voucher Diskon Admin lengkap dengan tabel daftar kode diskon,
 * status aktif/nonaktif, serta dialog Tambah/Edit Diskon.
 */
public class AdminDiskonPanel extends JPanel {

    private final AplikasiKafe aplikasi;
    private List<Diskon> daftarDiskon = new ArrayList<>();
    private final DefaultTableModel tableModel;
    private final JTable tabelDiskon;
    private final JLabel lblSubInfo;

    public AdminDiskonPanel(AplikasiKafe aplikasi) {
        super(new java.awt.BorderLayout());
        this.aplikasi = aplikasi;
        setBackground(ThemeConfig.CANVAS_BG);

        com.jemu.ui.components.ScrollablePanel konten = new com.jemu.ui.components.ScrollablePanel(
                new MigLayout("wrap 1, fillx, insets 24", "[grow, fill]", "[]16[]"));
        konten.setBackground(ThemeConfig.CANVAS_BG);

        // Header
        JPanel header = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        header.setOpaque(false);

        JPanel judulBox = new JPanel(new MigLayout("insets 0, gapy 2, wrap 1"));
        judulBox.setOpaque(false);
        JLabel lblJudul = new JLabel("Kelola Voucher Diskon");
        lblJudul.setFont(ThemeConfig.FONT_TITLE);
        lblJudul.setForeground(ThemeConfig.TEXT_PRIMARY);
        lblSubInfo = new JLabel("Atur persentase potongan harga dan syarat minimum belanja pelanggan.");
        lblSubInfo.setFont(ThemeConfig.FONT_BODY);
        lblSubInfo.setForeground(ThemeConfig.TEXT_SECONDARY);
        judulBox.add(lblJudul);
        judulBox.add(lblSubInfo);

        PrimaryButton btnTambah = new PrimaryButton("+ Tambah Diskon");
        btnTambah.addActionListener(e -> bukaDialogDiskon(null));

        header.add(judulBox, "growx");
        header.add(btnTambah);

        // Kartu Tabel Diskon
        RoundedCard cardTabel = new RoundedCard(new MigLayout("insets 0, fill", "[grow,fill]", "[grow,fill]"));

        tableModel = new DefaultTableModel(
                new Object[] {"Kode Voucher", "Persentase Potongan", "Minimum Subtotal", "Status", "Aksi"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 4;
            }
        };

        tabelDiskon = new JTable(tableModel);
        tabelDiskon.setRowHeight(52);
        tabelDiskon.setShowVerticalLines(false);
        tabelDiskon.getTableHeader().setReorderingAllowed(false);

        // Kolom Kode Voucher tebal
        tabelDiskon.getColumnModel().getColumn(0).setCellRenderer((tbl, val, sel, foc, row, col) -> {
            JPanel p = new JPanel(new MigLayout("insets 0 12 0 12, aligny center"));
            p.setBackground(sel ? ThemeConfig.MINT_TINT : ThemeConfig.SURFACE);
            p.add(new StatusBadge(String.valueOf(val), StatusBadge.Tipe.MINT));
            return p;
        });

        DefaultTableCellRenderer tengahBold = new DefaultTableCellRenderer();
        tengahBold.setHorizontalAlignment(SwingConstants.CENTER);
        tengahBold.setFont(ThemeConfig.FONT_BODY_BOLD);
        tabelDiskon.getColumnModel().getColumn(1).setCellRenderer(tengahBold);

        DefaultTableCellRenderer kananRenderer = new DefaultTableCellRenderer();
        kananRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        tabelDiskon.getColumnModel().getColumn(2).setCellRenderer(kananRenderer);

        tabelDiskon.getColumnModel().getColumn(3).setCellRenderer((tbl, val, sel, foc, row, col) -> {
            JPanel p = new JPanel(new MigLayout("insets 0, align center"));
            p.setBackground(sel ? ThemeConfig.MINT_TINT : ThemeConfig.SURFACE);
            p.add(StatusBadge.otomatis(String.valueOf(val)));
            return p;
        });

        tabelDiskon.getColumnModel().getColumn(4).setPreferredWidth(190);
        tabelDiskon.getColumnModel().getColumn(4).setCellRenderer(new AksiDiskonRenderer());
        tabelDiskon.getColumnModel().getColumn(4).setCellEditor(new AksiDiskonEditor());

        JScrollPane scroll = new JScrollPane(tabelDiskon);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(ThemeConfig.SURFACE);
        cardTabel.add(scroll, "grow");

        konten.add(header, "growx");
        konten.add(cardTabel, "growx, h 440!");

        JScrollPane rootScroll = new JScrollPane(konten);
        rootScroll.setBorder(BorderFactory.createEmptyBorder());
        rootScroll.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        rootScroll.getVerticalScrollBar().setUnitIncrement(16);
        rootScroll.getViewport().setBackground(ThemeConfig.CANVAS_BG);
        add(rootScroll, java.awt.BorderLayout.CENTER);
    }

    public void segarkanData() {
        if (aplikasi.getSistem().getPenggunaAktif() == null) {
            return;
        }
        if (tabelDiskon.isEditing()) {
            tabelDiskon.getCellEditor().stopCellEditing();
        }
        daftarDiskon = aplikasi.getSistem().ambilSemuaDiskon();
        tableModel.setRowCount(0);

        int jmlAktif = 0;
        for (Diskon d : daftarDiskon) {
            if (d.isAktif()) {
                jmlAktif++;
            }
            tableModel.addRow(new Object[] {
                d.getKode(),
                d.getPersentase() + "%",
                FormatUtil.formatRupiah(d.getMinSubtotal()),
                d.isAktif() ? "Aktif" : "Nonaktif",
                d.getKode()
            });
        }
        lblSubInfo.setText(String.format(
                "Total %d kode voucher terdaftar (%d aktif siap dipakai Kasir, %d nonaktif).",
                daftarDiskon.size(), jmlAktif, daftarDiskon.size() - jmlAktif));
    }

    private void toggleStatusDiskon(Diskon d) {
        boolean baru = !d.isAktif();
        aplikasi.getSistem().ubahStatusDiskon(d.getKode(), baru);
        segarkanData();
        ToastManager.sukses(aplikasi, String.format("Voucher %s diubah menjadi %s.",
                d.getKode(), baru ? "Aktif" : "Nonaktif"));
    }

    private void bukaDialogDiskon(Diskon diskonLama) {
        boolean modeEdit = (diskonLama != null);
        JDialog dialog = new JDialog(
                aplikasi,
                modeEdit ? "Edit Diskon — " + diskonLama.getKode() : "Tambah Voucher Diskon",
                true);
        dialog.setLayout(new MigLayout("insets 24 26 22 26, fillx, wrap 2, gap 12 12", "[145!][260!,grow,fill]"));
        dialog.getContentPane().setBackground(ThemeConfig.SURFACE);

        JTextField txtKode = new JTextField(modeEdit ? diskonLama.getKode() : "");
        txtKode.setEditable(!modeEdit);
        txtKode.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: HEMAT10");
        txtKode.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);

        JSpinner spPersen = new JSpinner(new SpinnerNumberModel(
                modeEdit ? diskonLama.getPersentase() : 10, 1, 100, 1));
        spPersen.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

        JTextField txtMinSubtotal = new JTextField(
                modeEdit ? String.valueOf(diskonLama.getMinSubtotal()) : "50000");
        txtMinSubtotal.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: 50000");
        txtMinSubtotal.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);

        JCheckBox chkAktif = new JCheckBox("Aktifkan voucher ini untuk transaksi Kasir",
                !modeEdit || diskonLama.isAktif());
        chkAktif.setOpaque(false);
        chkAktif.setFont(ThemeConfig.FONT_BODY);

        dialog.add(buatLabel("Kode Voucher"));
        dialog.add(txtKode, "h 40!");
        dialog.add(buatLabel("Persentase (%)"));
        dialog.add(spPersen, "h 40!");
        dialog.add(buatLabel("Minimum Subtotal (Rp)"));
        dialog.add(txtMinSubtotal, "h 40!");
        dialog.add(new JLabel(""));
        dialog.add(chkAktif);

        JPanel footer = new JPanel(new MigLayout("insets 10 0 0 0, fillx", "push[][]"));
        footer.setOpaque(false);
        SecondaryButton btnBatal = new SecondaryButton("Batal");
        PrimaryButton btnSimpan = new PrimaryButton(modeEdit ? "Simpan Perubahan" : "Simpan Diskon");

        btnBatal.addActionListener(e -> dialog.dispose());
        btnSimpan.addActionListener(e -> {
            try {
                String kode = txtKode.getText().trim().toUpperCase(Locale.ROOT);
                int persen = (Integer) spPersen.getValue();
                long minSub = FormatUtil.parseRupiah(txtMinSubtotal.getText());
                Diskon baru = new Diskon(kode, persen, minSub, chkAktif.isSelected());

                aplikasi.getSistem().simpanDiskon(baru);
                dialog.dispose();
                segarkanData();
                ToastManager.sukses(aplikasi, "Voucher diskon '" + kode + "' berhasil disimpan.");
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Validasi Diskon", JOptionPane.WARNING_MESSAGE);
            }
        });

        footer.add(btnBatal);
        footer.add(btnSimpan);
        dialog.add(footer, "span 2, growx");

        dialog.pack();
        dialog.setLocationRelativeTo(aplikasi);
        dialog.setVisible(true);
    }

    private static JLabel buatLabel(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        l.setForeground(ThemeConfig.TEXT_PRIMARY);
        return l;
    }

    private static JButton buatTombolAksi(String teks, boolean merah) {
        JButton b = new JButton(teks);
        b.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFocusable(false);
        if (merah) {
            b.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; background: #FEF2F2; foreground: #DC2626; borderColor: #FECACA; "
                    + "hoverBackground: #FEE2E2; borderWidth: 1; focusWidth: 0; margin: 4,10,4,10");
        } else {
            b.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; background: #F4F6F8; foreground: #182026; borderColor: #E6EAEE; "
                    + "hoverBackground: #E8ECEF; borderWidth: 1; focusWidth: 0; margin: 4,10,4,10");
        }
        return b;
    }

    private final class AksiDiskonRenderer implements TableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JPanel p = new JPanel(new MigLayout("insets 0 6 0 6, gap 6, align center"));
            p.setBackground(isSelected ? ThemeConfig.MINT_TINT : ThemeConfig.SURFACE);
            if (row >= 0 && row < daftarDiskon.size()) {
                Diskon d = daftarDiskon.get(row);
                p.add(buatTombolAksi("Edit", false));
                p.add(buatTombolAksi(d.isAktif() ? "Nonaktifkan" : "Aktifkan", d.isAktif()));
            }
            return p;
        }
    }

    private final class AksiDiskonEditor extends AbstractCellEditor implements TableCellEditor {

        private Diskon itemAktif;

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean isSelected, int row, int column) {
            JPanel p = new JPanel(new MigLayout("insets 0 6 0 6, gap 6, align center"));
            p.setBackground(ThemeConfig.MINT_TINT);
            if (row >= 0 && row < daftarDiskon.size()) {
                itemAktif = daftarDiskon.get(row);
                JButton btnEdit = buatTombolAksi("Edit", false);
                JButton btnToggle = buatTombolAksi(
                        itemAktif.isAktif() ? "Nonaktifkan" : "Aktifkan", itemAktif.isAktif());

                Diskon target = itemAktif;
                btnEdit.addActionListener(e -> {
                    fireEditingStopped();
                    bukaDialogDiskon(target);
                });
                btnToggle.addActionListener(e -> {
                    fireEditingStopped();
                    toggleStatusDiskon(target);
                });
                p.add(btnEdit);
                p.add(btnToggle);
            }
            return p;
        }

        @Override
        public Object getCellEditorValue() {
            return itemAktif != null ? itemAktif.getKode() : "";
        }
    }
}
