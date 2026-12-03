package main.java.model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

/**
 * Pesanan
 *  - ASSOCIATION : punya Pelanggan, Pembayaran, Kasir, dan ArrayList<Menu> (1..*)
 *  - INTERFACE   : implements CetakStruk -> wajib punya cetakStruk()
 */
public class Pesanan implements CetakStruk {
    private static final double TARIF_SERVICE = 0.05; // service charge 5%
    private static final double TARIF_PB1 = 0.10;     // PB1 10% dari subtotal

    public static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private int id;                      // primary key dari database
    private String noStruk;
    private String salesNo;
    private String namaToko;
    private LocalDateTime tanggal;
    private Kasir kasir;
    private double subtotal;
    private double serviceCharge;
    private double pb1;
    private double grandTotal;
    private ArrayList<Menu> listMenu;
    private Pelanggan pelanggan;
    private Pembayaran pembayaran;

    private Path strukFile;              // lokasi file struk terakhir yang dicetak

    public Pesanan(String ns, String sn, String nt, LocalDateTime t, Kasir k, Pelanggan pl, Pembayaran pb) {
        this.noStruk = ns;
        this.salesNo = sn;
        this.namaToko = nt;
        this.tanggal = t;
        this.kasir = k;
        this.pelanggan = pl;
        this.pembayaran = pb;
        this.listMenu = new ArrayList<>();
    }

    public Pesanan() {
        this("", "", "Rumah Sejoli", LocalDateTime.now(), null, new Pelanggan(), new Pembayaran());
    }

    public void setId(int id) { this.id = id; }
    public void setNoStruk(String ns) { this.noStruk = ns; }
    public void setSalesNo(String sn) { this.salesNo = sn; }
    public void setNamaToko(String nt) { this.namaToko = nt; }
    public void setTanggal(LocalDateTime t) { this.tanggal = t; }
    public void setKasir(Kasir k) { this.kasir = k; }
    public void setPelanggan(Pelanggan pl) { this.pelanggan = pl; }
    public void setPembayaran(Pembayaran pb) { this.pembayaran = pb; }

    public void addMenu(Menu m) {
        // Kalau menu yang sama sudah ada di pesanan, jumlahnya ditambah saja
        for (Menu ada : listMenu) {
            if (ada.getId() != 0 && ada.getId() == m.getId()) {
                ada.setJumlah(ada.getJumlah() + m.getJumlah());
                return;
            }
        }
        listMenu.add(m);
    }

    public void removeMenu(Menu m) {
        listMenu.remove(m);
    }

    public int getId() { return id; }
    public String getNoStruk() { return noStruk; }
    public String getSalesNo() { return salesNo; }
    public String getNamaToko() { return namaToko; }
    public LocalDateTime getTanggal() { return tanggal; }
    public Kasir getKasir() { return kasir; }
    public double getSubtotal() { return subtotal; }
    public double getServiceCharge() { return serviceCharge; }
    public double getPb1() { return pb1; }
    public double getGrandTotal() { return grandTotal; }
    public ArrayList<Menu> getListMenu() { return listMenu; }
    public Pelanggan getPelanggan() { return pelanggan; }
    public Pembayaran getPembayaran() { return pembayaran; }
    public Path getStrukFile() { return strukFile; }

    // ===== Getter untuk kolom TableView riwayat (PropertyValueFactory) =====
    public String getTanggalText() { return tanggal.format(FORMAT_TANGGAL); }
    public String getNamaPelanggan() { return pelanggan.getNama(); }
    public String getTipePesanan() { return pelanggan.getTipePesanan(); }
    public String getMetodeBayar() { return pembayaran == null ? "-" : pembayaran.getMetode(); }
    public String getGrandTotalText() { return Rupiah.format(hitungGrandTotal()); }

    // total qty semua item (di struk: "13 items")
    public int getJumlahItem() {
        int total = 0;
        for (Menu m : listMenu) total += m.getJumlah();
        return total;
    }

    public double hitungSubtotal() {
        subtotal = 0;
        for (Menu m : listMenu) subtotal += m.hitungTotal();
        return subtotal;
    }

    public double hitungServiceCharge() {
        serviceCharge = Math.round(hitungSubtotal() * TARIF_SERVICE);
        return serviceCharge;
    }

    public double hitungPb1() {
        pb1 = Math.round(hitungSubtotal() * TARIF_PB1);
        return pb1;
    }

    public double hitungGrandTotal() {
        grandTotal = hitungSubtotal() + hitungServiceCharge() + hitungPb1();
        return grandTotal;
    }

    // ===== Implementasi interface CetakStruk =====
    // Struk dibuat dari template Struk.html lalu disimpan ke struk/STRUK-<noStruk>.html.
    // File ini ditampilkan di WebView oleh controller.
    @Override
    public void cetakStruk() {
        hitungGrandTotal();
        try {
            // 1. Baca template dari folder resources
            String html;
            try (InputStream in = Pesanan.class.getResourceAsStream(TEMPLATE)) {
                if (in == null) throw new IOException("Template " + TEMPLATE + " tidak ditemukan");
                html = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }

            // 2. Baris item: nama di atas, "qty x @harga ...... total" di bawah
            StringBuilder items = new StringBuilder();
            for (Menu m : listMenu) {
                items.append("<div class=\"item\"><div>").append(esc(m.getNama())).append("</div>")
                     .append("<div class=\"baris\"><span>").append(m.getJumlah()).append("x &nbsp; @")
                     .append(Rupiah.format(m.getHarga())).append("</span><span>")
                     .append(Rupiah.format(m.hitungTotal())).append("</span></div></div>\n");
            }

            // 3. Baris kembalian hanya muncul kalau ada kembalian (pembayaran tunai)
            String kembalian = "";
            if (pembayaran != null && pembayaran.getKembalian() > 0) {
                kembalian = "<div class=\"baris\"><span>Kembalian</span><span>"
                        + Rupiah.format(pembayaran.getKembalian()) + "</span></div>";
            }

            // 4. Isi placeholder
            html = html.replace("{{NAMA_TOKO}}", esc(namaToko))
                       .replace("{{NO_STRUK}}", esc(noStruk))
                       .replace("{{SALES_NO}}", esc(salesNo))
                       .replace("{{TANGGAL}}", esc(getTanggalText()))
                       .replace("{{PELANGGAN}}", esc(pelanggan.getNama()))
                       .replace("{{MEJA}}", "TAKE AWAY".equals(pelanggan.getTipePesanan()) ? "-" : String.valueOf(pelanggan.getNoMeja()))
                       .replace("{{TIPE}}", esc(pelanggan.getTipePesanan()))
                       .replace("{{KASIR}}", kasir == null ? "-" : esc(kasir.getNama()))
                       .replace("{{ITEMS}}", items.toString())
                       .replace("{{JUMLAH_ITEM}}", String.valueOf(getJumlahItem()))
                       .replace("{{SUBTOTAL}}", Rupiah.format(subtotal))
                       .replace("{{SERVICE}}", Rupiah.format(serviceCharge))
                       .replace("{{PB1}}", Rupiah.format(pb1))
                       .replace("{{GRAND_TOTAL}}", Rupiah.format(grandTotal))
                       .replace("{{METODE}}", pembayaran == null ? "-" : esc(pembayaran.getMetode()))
                       .replace("{{BAYAR}}", pembayaran == null ? "0" : Rupiah.format(pembayaran.getJumlahBayar()))
                       .replace("{{KEMBALIAN}}", kembalian);

            // 5. Simpan file
            Path folder = Paths.get(OUTPUT_FOLDER);
            Files.createDirectories(folder);
            strukFile = folder.resolve("STRUK-" + noStruk + ".html").toAbsolutePath();
            Files.writeString(strukFile, html, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Gagal mencetak struk: " + e.getMessage(), e);
        }
    }

    // Supaya karakter < > & di data tidak merusak HTML
    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }

    @Override
    public String toString() {
        return noStruk + " | " + getTanggalText() + " | " + pelanggan + " | Rp " + Rupiah.format(hitungGrandTotal());
    }
}
