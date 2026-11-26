package com.jemu.ui.admin;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.AplikasiKafe;
import com.jemu.domain.Makanan;
import com.jemu.domain.MenuItem;
import com.jemu.domain.Minuman;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.ImageBox;
import com.jemu.ui.components.PillButton;
import com.jemu.ui.components.PrimaryButton;
import com.jemu.ui.components.RoundedCard;
import com.jemu.ui.components.SecondaryButton;
import com.jemu.ui.components.StatusBadge;
import com.jemu.ui.components.ToastManager;
import com.jemu.util.FormatUtil;
import java.awt.Component;
import java.awt.Cursor;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import net.miginfocom.swing.MigLayout;

/**
 * Modul Kelola Menu Admin lengkap dengan pencarian instan, filter pill kategori,
 * tabel ber-thumbnail {@link ImageBox} (tinggi baris 54px), serta dialog Tambah/Edit Menu dinamis.
 */
public class AdminMenuPanel extends JPanel {

    private static final String[] FILTER_LABELS = {
        "Semua", "Best Seller", "Makanan", "Coffee", "Non-Coffee", "Side Dish", "Nonaktif"
    };

    private final AplikasiKafe aplikasi;
    private final JTextField txtCari;
    private final Map<String, PillButton> filterPills = new LinkedHashMap<>();
    private String filterAktif = "Semua";

    private List<MenuItem> masterMenu = new ArrayList<>();
    private final List<MenuItem> menuTerfilter = new ArrayList<>();
    private final DefaultTableModel tableModel;
    private final JTable tabelMenu;
    private final JLabel lblRingkasanJumlah;

    public AdminMenuPanel(AplikasiKafe aplikasi) {
        super(new java.awt.BorderLayout());
        this.aplikasi = aplikasi;
        setBackground(ThemeConfig.CANVAS_BG);

        com.jemu.ui.components.ScrollablePanel konten = new com.jemu.ui.components.ScrollablePanel(
                new MigLayout("wrap 1, fillx, insets 24", "[grow, fill]", "[]16[]16[]"));
        konten.setBackground(ThemeConfig.CANVAS_BG);

        // =====================================================================
        // 1. HEADER + TOMBOL TAMBAH MENU
        // =====================================================================
        JPanel header = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        header.setOpaque(false);

        JPanel judulBox = new JPanel(new MigLayout("insets 0, gapy 2, wrap 1"));
        judulBox.setOpaque(false);
        JLabel lblJudul = new JLabel("Kelola Katalog Menu");
        lblJudul.setFont(ThemeConfig.FONT_TITLE);
        lblJudul.setForeground(ThemeConfig.TEXT_PRIMARY);
        lblRingkasanJumlah = new JLabel("Memuat daftar menu...");
        lblRingkasanJumlah.setFont(ThemeConfig.FONT_BODY);
        lblRingkasanJumlah.setForeground(ThemeConfig.TEXT_SECONDARY);
        judulBox.add(lblJudul);
        judulBox.add(lblRingkasanJumlah);

        PrimaryButton btnTambah = new PrimaryButton("+ Tambah Menu");
        btnTambah.addActionListener(e -> bukaDialogFormMenu(null));

        header.add(judulBox, "growx");
        header.add(btnTambah);

        // =====================================================================
        // 2. TOOLBAR PENCARIAN + FILTER PILL KAPSUL
        // =====================================================================
        RoundedCard cardToolbar = new RoundedCard(
                new MigLayout("insets 14 16 14 16, fillx, wrap 1, gapy 10", "[grow,fill]"));

        txtCari = new JTextField();
        txtCari.setFont(ThemeConfig.FONT_BODY);
        txtCari.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,
                "Cari berdasarkan nama menu, ID (MNU-01), atau detail penyajian...");
        txtCari.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);
        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                terapkanFilterTabel();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                terapkanFilterTabel();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                terapkanFilterTabel();
            }
        });

        JPanel barPills = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 4));
        barPills.setOpaque(false);
        for (String label : FILTER_LABELS) {
            PillButton pill = new PillButton(label, label.equals(filterAktif));
            pill.addActionListener(e -> {
                filterAktif = label;
                for (Map.Entry<String, PillButton> en : filterPills.entrySet()) {
                    en.getValue().setAktifPill(en.getKey().equals(label));
                }
                terapkanFilterTabel();
            });
            filterPills.put(label, pill);
            barPills.add(pill);
        }

        cardToolbar.add(txtCari, "h 40!, growx");
        cardToolbar.add(barPills, "growx");

        // =====================================================================
        // 3. TABEL MENU (ROW HEIGHT 54PX, TANPA GARIS VERTIKAL)
        // =====================================================================
        RoundedCard cardTabel = new RoundedCard(new MigLayout("insets 0, fill", "[grow,fill]", "[grow,fill]"));

        tableModel = new DefaultTableModel(
                new Object[] {"Foto", "ID", "Nama Menu", "Grup & Detail", "Harga Jual", "Harga Modal (HPP)", "Status", "Aksi"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 7;
            }
        };

        tabelMenu = new JTable(tableModel);
        tabelMenu.setRowHeight(54);
        tabelMenu.setShowVerticalLines(false);
        tabelMenu.getTableHeader().setReorderingAllowed(false);

        // Lebar kolom proporsional
        tabelMenu.getColumnModel().getColumn(0).setPreferredWidth(64);
        tabelMenu.getColumnModel().getColumn(0).setMaxWidth(72);
        tabelMenu.getColumnModel().getColumn(1).setPreferredWidth(80);
        tabelMenu.getColumnModel().getColumn(1).setMaxWidth(95);
        tabelMenu.getColumnModel().getColumn(2).setPreferredWidth(230);
        tabelMenu.getColumnModel().getColumn(3).setPreferredWidth(165);
        tabelMenu.getColumnModel().getColumn(4).setPreferredWidth(115);
        tabelMenu.getColumnModel().getColumn(5).setPreferredWidth(130);
        tabelMenu.getColumnModel().getColumn(6).setPreferredWidth(105);
        tabelMenu.getColumnModel().getColumn(7).setPreferredWidth(185);
        tabelMenu.getColumnModel().getColumn(7).setMinWidth(175);

        // Kolom 0: Thumbnail ImageBox 38x38
        tabelMenu.getColumnModel().getColumn(0).setCellRenderer((tbl, val, sel, foc, row, col) -> {
            JPanel p = new JPanel(new MigLayout("insets 0, align center"));
            p.setBackground(sel ? ThemeConfig.MINT_TINT : ThemeConfig.SURFACE);
            if (row >= 0 && row < menuTerfilter.size()) {
                MenuItem m = menuTerfilter.get(row);
                JLabel ico = new JLabel(ImageBox.buatThumbnailIcon(m.getGambarPath(), m.getNama(), 38, 38, 10));
                p.add(ico);
            }
            return p;
        });

        // Kolom 2: Nama Menu + Badge Best Seller
        tabelMenu.getColumnModel().getColumn(2).setCellRenderer((tbl, val, sel, foc, row, col) -> {
            JPanel p = new JPanel(new MigLayout("insets 0 8 0 8, gap 8, aligny center"));
            p.setBackground(sel ? ThemeConfig.MINT_TINT : ThemeConfig.SURFACE);
            if (row >= 0 && row < menuTerfilter.size()) {
                MenuItem m = menuTerfilter.get(row);
                JLabel lblNama = new JLabel(m.getNama());
                lblNama.setFont(ThemeConfig.FONT_BODY_BOLD);
                lblNama.setForeground(ThemeConfig.TEXT_PRIMARY);
                p.add(lblNama);
                if (m.isBestSeller()) {
                    p.add(new StatusBadge("★ Best Seller", StatusBadge.Tipe.WARNING));
                }
            }
            return p;
        });

        // Kolom 4 & 5: Harga Jual & Harga Modal rata kanan
        DefaultTableCellRenderer hargaJualRenderer = new DefaultTableCellRenderer();
        hargaJualRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        hargaJualRenderer.setFont(ThemeConfig.FONT_BODY_BOLD);
        tabelMenu.getColumnModel().getColumn(4).setCellRenderer(hargaJualRenderer);

        DefaultTableCellRenderer hargaModalRenderer = new DefaultTableCellRenderer();
        hargaModalRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        tabelMenu.getColumnModel().getColumn(5).setCellRenderer(hargaModalRenderer);

        // Kolom 6: StatusBadge
        tabelMenu.getColumnModel().getColumn(6).setCellRenderer((tbl, val, sel, foc, row, col) -> {
            JPanel p = new JPanel(new MigLayout("insets 0, align center"));
            p.setBackground(sel ? ThemeConfig.MINT_TINT : ThemeConfig.SURFACE);
            p.add(StatusBadge.otomatis(String.valueOf(val)));
            return p;
        });

        // Kolom 7: Tombol Edit & Nonaktifkan/Aktifkan
        tabelMenu.getColumnModel().getColumn(7).setCellRenderer(new AksiMenuRenderer());
        tabelMenu.getColumnModel().getColumn(7).setCellEditor(new AksiMenuEditor());

        JScrollPane scroll = new JScrollPane(tabelMenu);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(ThemeConfig.SURFACE);
        cardTabel.add(scroll, "grow");

        konten.add(header, "growx");
        konten.add(cardToolbar, "growx");
        konten.add(cardTabel, "growx, h 500!");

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
        if (tabelMenu.isEditing()) {
            tabelMenu.getCellEditor().stopCellEditing();
        }
        masterMenu = aplikasi.getSistem().ambilSemuaMenu();
        terapkanFilterTabel();
    }

    private void terapkanFilterTabel() {
        if (tabelMenu.isEditing()) {
            tabelMenu.getCellEditor().stopCellEditing();
        }
        String kataKunci = txtCari.getText() == null ? "" : txtCari.getText().trim().toLowerCase(Locale.ROOT);
        menuTerfilter.clear();
        tableModel.setRowCount(0);

        int jmlTersedia = 0;
        for (MenuItem m : masterMenu) {
            if (m.isTersedia()) {
                jmlTersedia++;
            }
            if (!cocokFilterKategori(m)) {
                continue;
            }
            if (!kataKunci.isEmpty()) {
                String gabungan = (m.getIdMenu() + " " + m.getNama() + " " + m.getGrupMenu() + " " + m.getDetail())
                        .toLowerCase(Locale.ROOT);
                if (!gabungan.contains(kataKunci)) {
                    continue;
                }
            }
            menuTerfilter.add(m);
            tableModel.addRow(new Object[] {
                m.getGambarPath(),
                m.getIdMenu(),
                m.getNama(),
                m.getGrupMenu() + " • " + m.getDetail(),
                FormatUtil.formatRupiah(m.getHargaRupiah()),
                FormatUtil.formatRupiah(m.getHargaModal()),
                m.isTersedia() ? "Tersedia" : "Nonaktif",
                m.getIdMenu()
            });
        }

        lblRingkasanJumlah.setText(String.format(
                "Menampilkan %d dari %d menu (%d aktif tersedia, %d nonaktif)",
                menuTerfilter.size(), masterMenu.size(), jmlTersedia, masterMenu.size() - jmlTersedia));
    }

    private boolean cocokFilterKategori(MenuItem m) {
        return switch (filterAktif) {
            case "Best Seller" -> m.isBestSeller();
            case "Makanan" -> "Makanan".equals(m.getGrupMenu());
            case "Coffee" -> "Coffee".equals(m.getGrupMenu());
            case "Non-Coffee" -> "Non-Coffee".equals(m.getGrupMenu());
            case "Side Dish" -> "Side Dish".equals(m.getGrupMenu());
            case "Nonaktif" -> !m.isTersedia();
            default -> true;
        };
    }

    private void toggleKetersediaanMenu(MenuItem menu) {
        boolean statusBaru = !menu.isTersedia();
        aplikasi.getSistem().ubahKetersediaanMenu(menu.getIdMenu(), statusBaru);
        segarkanData();
        ToastManager.sukses(aplikasi, String.format("Menu '%s' diubah menjadi %s.",
                menu.getNama(), statusBaru ? "Tersedia" : "Nonaktif"));
    }

    private void bukaDialogFormMenu(MenuItem menuLama) {
        boolean modeEdit = (menuLama != null);
        JDialog dialog = new JDialog(aplikasi, modeEdit ? "Edit Menu — " + menuLama.getIdMenu() : "Tambah Menu Baru", true);
        dialog.setLayout(new MigLayout("insets 24 26 22 26, fillx, wrap 2, gap 12 12", "[135!][320!,grow,fill]"));
        dialog.getContentPane().setBackground(ThemeConfig.SURFACE);

        String idAwal = modeEdit ? menuLama.getIdMenu() : aplikasi.getSistem().buatIdMenuBerikutnya();

        JTextField txtId = new JTextField(idAwal);
        txtId.setEditable(false);
        txtId.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);

        JTextField txtNama = new JTextField(modeEdit ? menuLama.getNama() : "");
        txtNama.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: Caramel Macchiato");
        txtNama.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);

        JComboBox<String> cbJenis = new JComboBox<>(new String[] {"Makanan", "Minuman"});
        cbJenis.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.COMBO_STYLE);

        JComboBox<String> cbGrup = new JComboBox<>(new String[] {"Makanan", "Coffee", "Non-Coffee", "Side Dish"});
        cbGrup.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.COMBO_STYLE);

        JLabel lblDinamisDetail = new JLabel("Kategori Makanan");
        lblDinamisDetail.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lblDinamisDetail.setForeground(ThemeConfig.TEXT_PRIMARY);

        JComboBox<String> cbDetail = new JComboBox<>();
        cbDetail.setEditable(true);
        cbDetail.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.COMBO_STYLE);

        Runnable sesuaikanOpsiDetail = () -> {
            String jenis = String.valueOf(cbJenis.getSelectedItem());
            Object nilaiSebelumnya = cbDetail.getEditor().getItem();
            cbDetail.removeAllItems();
            if ("Makanan".equals(jenis)) {
                lblDinamisDetail.setText("Kategori Makanan");
                cbDetail.addItem("Hidangan Utama");
                cbDetail.addItem("Camilan");
            } else {
                lblDinamisDetail.setText("Penyajian Minuman");
                cbDetail.addItem("Dingin");
                cbDetail.addItem("Panas");
            }
            if (nilaiSebelumnya != null && !nilaiSebelumnya.toString().isBlank()) {
                cbDetail.setSelectedItem(nilaiSebelumnya.toString());
            }
        };

        cbJenis.addActionListener(e -> {
            String jenis = String.valueOf(cbJenis.getSelectedItem());
            if ("Makanan".equals(jenis) && ("Coffee".equals(cbGrup.getSelectedItem()) || "Non-Coffee".equals(cbGrup.getSelectedItem()))) {
                cbGrup.setSelectedItem("Makanan");
            } else if ("Minuman".equals(jenis) && ("Makanan".equals(cbGrup.getSelectedItem()) || "Side Dish".equals(cbGrup.getSelectedItem()))) {
                cbGrup.setSelectedItem("Coffee");
            }
            sesuaikanOpsiDetail.run();
        });

        if (modeEdit) {
            cbJenis.setSelectedItem(menuLama.getJenis());
            cbGrup.setSelectedItem(menuLama.getGrupMenu());
            sesuaikanOpsiDetail.run();
            cbDetail.setSelectedItem(menuLama.getDetail());
        } else {
            sesuaikanOpsiDetail.run();
        }

        JTextField txtHargaJual = new JTextField(modeEdit ? String.valueOf(menuLama.getHargaRupiah()) : "");
        txtHargaJual.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: 28000");
        txtHargaJual.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);

        JTextField txtHargaModal = new JTextField(modeEdit ? String.valueOf(menuLama.getHargaModal()) : "");
        txtHargaModal.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: 12000");
        txtHargaModal.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);

        String pathDefault = modeEdit && menuLama.getGambarPath() != null
                ? menuLama.getGambarPath()
                : "/images/menu/mnu_01.jpg";
        JTextField txtGambar = new JTextField(pathDefault);
        txtGambar.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);

        ImageBox previewFoto = new ImageBox(pathDefault, txtNama.getText(), 52, 52, 12);
        SecondaryButton btnPilihGambar = new SecondaryButton("Pilih...");
        btnPilihGambar.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("Gambar JPG/PNG", "jpg", "jpeg", "png"));
            if (chooser.showOpenDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                File f = chooser.getSelectedFile();
                txtGambar.setText(f.getAbsolutePath());
                previewFoto.setGambar(f.getAbsolutePath(), txtNama.getText());
            }
        });
        txtGambar.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                previewFoto.setGambar(txtGambar.getText().trim(), txtNama.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                previewFoto.setGambar(txtGambar.getText().trim(), txtNama.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                previewFoto.setGambar(txtGambar.getText().trim(), txtNama.getText());
            }
        });

        JPanel panelGambar = new JPanel(new MigLayout("insets 0, gap 8, fillx", "[][grow,fill][]"));
        panelGambar.setOpaque(false);
        panelGambar.add(previewFoto, "w 52!, h 52!");
        panelGambar.add(txtGambar, "h 40!, growx");
        panelGambar.add(btnPilihGambar, "h 40!");

        JCheckBox chkBestSeller = new JCheckBox("Tandai sebagai Menu Best Seller (★)",
                modeEdit && menuLama.isBestSeller());
        chkBestSeller.setOpaque(false);
        chkBestSeller.setFont(ThemeConfig.FONT_BODY);

        JCheckBox chkTersedia = new JCheckBox("Menu Aktif / Tersedia untuk Dijual",
                !modeEdit || menuLama.isTersedia());
        chkTersedia.setOpaque(false);
        chkTersedia.setFont(ThemeConfig.FONT_BODY);

        dialog.add(buatLabelForm("ID Menu"));
        dialog.add(txtId, "h 40!");
        dialog.add(buatLabelForm("Nama Menu"));
        dialog.add(txtNama, "h 40!");
        dialog.add(buatLabelForm("Jenis Menu"));
        dialog.add(cbJenis, "h 40!");
        dialog.add(buatLabelForm("Grup Menu"));
        dialog.add(cbGrup, "h 40!");
        dialog.add(lblDinamisDetail);
        dialog.add(cbDetail, "h 40!");
        dialog.add(buatLabelForm("Harga Jual (Rp)"));
        dialog.add(txtHargaJual, "h 40!");
        dialog.add(buatLabelForm("Harga Modal / HPP (Rp)"));
        dialog.add(txtHargaModal, "h 40!");
        dialog.add(buatLabelForm("Foto Menu"));
        dialog.add(panelGambar, "growx");
        dialog.add(new JLabel(""));
        dialog.add(chkBestSeller);
        dialog.add(new JLabel(""));
        dialog.add(chkTersedia);

        JPanel footerBtn = new JPanel(new MigLayout("insets 10 0 0 0, fillx", "push[][]"));
        footerBtn.setOpaque(false);
        SecondaryButton btnBatal = new SecondaryButton("Batal");
        PrimaryButton btnSimpan = new PrimaryButton(modeEdit ? "Simpan Perubahan" : "Simpan Menu");

        btnBatal.addActionListener(e -> dialog.dispose());
        btnSimpan.addActionListener(e -> {
            try {
                String nama = txtNama.getText().trim();
                long hargaJual = FormatUtil.parseRupiah(txtHargaJual.getText());
                long hargaModal = FormatUtil.parseRupiah(txtHargaModal.getText());
                String jenis = String.valueOf(cbJenis.getSelectedItem());
                String grup = String.valueOf(cbGrup.getSelectedItem());
                Object rawDetail = cbDetail.isEditable() ? cbDetail.getEditor().getItem() : cbDetail.getSelectedItem();
                String detail = rawDetail == null ? "" : rawDetail.toString().trim();
                String gambar = txtGambar.getText().trim().isEmpty() ? null : txtGambar.getText().trim();

                MenuItem objekSimpan;
                if ("Makanan".equals(jenis)) {
                    objekSimpan = new Makanan(idAwal, nama, hargaJual, hargaModal, grup, detail,
                            chkBestSeller.isSelected(), gambar, chkTersedia.isSelected());
                } else {
                    objekSimpan = new Minuman(idAwal, nama, hargaJual, hargaModal, grup, detail,
                            chkBestSeller.isSelected(), gambar, chkTersedia.isSelected());
                }

                aplikasi.getSistem().simpanMenu(objekSimpan);
                dialog.dispose();
                segarkanData();
                ToastManager.sukses(aplikasi, "Data menu '" + nama + "' berhasil disimpan.");
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Validasi Menu", JOptionPane.WARNING_MESSAGE);
            }
        });

        footerBtn.add(btnBatal);
        footerBtn.add(btnSimpan);
        dialog.add(footerBtn, "span 2, growx");

        dialog.pack();
        dialog.setLocationRelativeTo(aplikasi);
        dialog.setVisible(true);
    }

    private static JLabel buatLabelForm(String teks) {
        JLabel lbl = new JLabel(teks);
        lbl.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lbl.setForeground(ThemeConfig.TEXT_PRIMARY);
        return lbl;
    }

    private static JButton buatTombolKecil(String teks, boolean merah) {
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

    private final class AksiMenuRenderer implements TableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JPanel p = new JPanel(new MigLayout("insets 0 6 0 6, gap 6, align center"));
            p.setBackground(isSelected ? ThemeConfig.MINT_TINT : ThemeConfig.SURFACE);
            if (row >= 0 && row < menuTerfilter.size()) {
                MenuItem m = menuTerfilter.get(row);
                p.add(buatTombolKecil("Edit", false));
                p.add(buatTombolKecil(m.isTersedia() ? "Nonaktifkan" : "Aktifkan", m.isTersedia()));
            }
            return p;
        }
    }

    private final class AksiMenuEditor extends AbstractCellEditor implements TableCellEditor {

        private MenuItem aktifItem;

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean isSelected, int row, int column) {
            JPanel p = new JPanel(new MigLayout("insets 0 6 0 6, gap 6, align center"));
            p.setBackground(ThemeConfig.MINT_TINT);
            if (row >= 0 && row < menuTerfilter.size()) {
                aktifItem = menuTerfilter.get(row);
                JButton btnEdit = buatTombolKecil("Edit", false);
                JButton btnToggle = buatTombolKecil(
                        aktifItem.isTersedia() ? "Nonaktifkan" : "Aktifkan", aktifItem.isTersedia());

                MenuItem target = aktifItem;
                btnEdit.addActionListener(e -> {
                    fireEditingStopped();
                    bukaDialogFormMenu(target);
                });
                btnToggle.addActionListener(e -> {
                    fireEditingStopped();
                    toggleKetersediaanMenu(target);
                });
                p.add(btnEdit);
                p.add(btnToggle);
            }
            return p;
        }

        @Override
        public Object getCellEditorValue() {
            return aktifItem != null ? aktifItem.getIdMenu() : "";
        }
    }
}
