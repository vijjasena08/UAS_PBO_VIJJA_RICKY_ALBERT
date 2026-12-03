package main.java.model;

public class Makanan extends Menu {
    private String jenis; // contoh: Nasi, Mie

    public Makanan(int id, String n, double h, int j, String je) {
        super(id, n, h, j);
        this.jenis = je;
    }

    public Makanan(String n, double h, int j, String je) {
        this(0, n, h, j, je);
    }

    public void setJenis(String je) { this.jenis = je; }
    public String getJenis() { return jenis; }

    @Override
    public String getKategori() {
        return "Makanan";
    }

    @Override
    public String getKeterangan() {
        return "Jenis: " + jenis;
    }

    @Override
    public Menu salin(int jumlah) {
        return new Makanan(getId(), getNama(), getHarga(), jumlah, jenis);
    }
}
