package com.kai.model;

public class KeretaEksekutif extends Kereta {

    private String tipeRecliningSeat;
    private String fasilitasLayanan;

    public KeretaEksekutif() {
        super();
    }

    public KeretaEksekutif(String namaKereta, String stasiunAsal, String stasiunTujuan,
                           String waktuBerangkat, String waktuTiba, String durasi, double hargaDasar,
                           String tipeRecliningSeat, String fasilitasLayanan) {
        super(namaKereta, stasiunAsal, stasiunTujuan, waktuBerangkat, waktuTiba, durasi, hargaDasar);
        this.tipeRecliningSeat = tipeRecliningSeat;
        this.fasilitasLayanan = fasilitasLayanan;
    }

    public String getTipeRecliningSeat() {
        return tipeRecliningSeat;
    }

    public void setTipeRecliningSeat(String tipeRecliningSeat) {
        this.tipeRecliningSeat = tipeRecliningSeat;
    }

    public String getFasilitasLayanan() {
        return fasilitasLayanan;
    }

    public void setFasilitasLayanan(String fasilitasLayanan) {
        this.fasilitasLayanan = fasilitasLayanan;
    }

    @Override
    public double hitungHargaTotal() {
        return getHargaDasar() * 1.25;
    }

    @Override
    public String getJenisKereta() {
        return "Eksekutif";
    }

    @Override
    public String getInfoFasilitas() {
        return tipeRecliningSeat + ", " + fasilitasLayanan;
    }
}