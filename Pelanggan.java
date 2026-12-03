package main.java.model;

public class Pelanggan {
    private String nama;
    private int noMeja;
    private String tipePesanan; // DINE IN / TAKE AWAY

    public Pelanggan(String n, int nm, String tp) {
        this.nama = n;
        this.noMeja = nm;
        this.tipePesanan = tp;
    }

    public Pelanggan() {
        this("", 0, "DINE IN");
    }

    public void setNama(String n) { this.nama = n; }
    public void setNoMeja(int nm) { this.noMeja = nm; }
    public void setTipePesanan(String tp) { this.tipePesanan = tp; }

    public String getNama() { return nama; }
    public int getNoMeja() { return noMeja; }
    public String getTipePesanan() { return tipePesanan; }

    // Nama wajib diisi; meja wajib > 0 untuk DINE IN (TAKE AWAY boleh 0)
    public boolean validate() {
        if (nama == null || nama.isBlank() || nama.length() > 50) return false;
        return "TAKE AWAY".equals(tipePesanan) || noMeja > 0;
    }

    @Override
    public String toString() {
        return nama + " (" + tipePesanan + ("DINE IN".equals(tipePesanan) ? ", meja " + noMeja : "") + ")";
    }
}
