package main.java.model;

/**
 * ABSTRACT class Menu (parent dari Makanan dan Minuman).
 * Tidak bisa dibuat langsung (new Menu(...) error), harus lewat Makanan / Minuman.
 */
public abstract class Menu {
    private int id;          // primary key dari database (tabel menu)
    private String nama;
    private double harga;
    private int jumlah;      // dipakai saat menu masuk ke pesanan (qty)

    public Menu(int id, String n, double h, int j) {
        this.id = id;
        this.nama = n;
        this.harga = h;
        this.jumlah = j;
    }

    public Menu(String n, double h, int j) {
        this(0, n, h, j);
    }

    public void setId(int id) { this.id = id; }
    public void setNama(String n) { this.nama = n; }
    public void setHarga(double h) { this.harga = h; }
    public void setJumlah(int j) { this.jumlah = j; }

    public int getId() { return id; }
    public String getNama() { return nama; }
    public double getHarga() { return harga; }
    public int getJumlah() { return jumlah; }

    // total harga satu baris item = harga x jumlah
    public double hitungTotal() {
        return harga * jumlah;
    }

    // Dipakai kolom tabel (PropertyValueFactory "hargaText" & "totalText")
    public String getHargaText() { return Rupiah.format(harga); }
    public String getTotalText() { return Rupiah.format(hitungTotal()); }

    // ===== Abstract method, di-override oleh Makanan dan Minuman =====
    public abstract String getKategori();

    // Info khusus child class (Makanan -> jenis, Minuman -> suhu)
    public abstract String getKeterangan();

    // Membuat salinan menu dengan jumlah tertentu untuk dimasukkan ke pesanan
    // (supaya jumlah di daftar menu tidak ikut berubah). Polymorphism:
    // Makanan menyalin dirinya sebagai Makanan, Minuman sebagai Minuman.
    public abstract Menu salin(int jumlah);

    // Validasi data menu sebelum disimpan
    public boolean validate() {
        return nama != null && !nama.isBlank() && nama.length() <= 50 && harga > 0;
    }

    // Dipakai saat objek ditampilkan sebagai teks (misal di ComboBox menu)
    @Override
    public String toString() {
        return nama + " - Rp " + Rupiah.format(harga);
    }
}
