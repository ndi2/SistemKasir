import java.sql.*;
import java.util.Scanner;
import java.text.SimpleDateFormat;
import java.util.Date;

public class Main {
    static Scanner input = new Scanner(System.in);
    public static void main(String[] args) {
        try {
            Connection conn = KoneksiDB.getConnection();
            if (conn == null) {
                System.out.println("Database tidak terhubung!");
                return;
            }

            System.out.println("=== INPUT DATA BARANG ===");
            System.out.print("ID Barang   : ");
            String id = input.nextLine();
            System.out.print("Nama Barang : ");
            String nama = input.nextLine();
            System.out.print("Harga       : ");
            double harga = input.nextDouble();
            System.out.print("Stok        : ");
            int stok = input.nextInt();
            input.nextLine();

            Barang barang = new Barang(id, nama, harga, stok);
            String sql = "INSERT INTO barang VALUES (?, ?, ?, ?)";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, barang.getIdBarang());
            ps.setString(2, barang.getNamaBarang());
            ps.setDouble(3, barang.getHarga());
            ps.setInt(4, barang.getStok());
            ps.executeUpdate();

            System.out.println("Data barang berhasil disimpan!");
            System.out.println("\n=== TRANSAKSI PENJUALAN ===");
            System.out.print(
                "Kode Member (kosong jika non-member): "
            );
            
            String kodeMember = input.nextLine();
            boolean member = !kodeMember.trim().isEmpty();

            Transaksi transaksi;
            if (member) {
                transaksi = new PenjualanMember();
            } else {
                transaksi = new PenjualanReguler();
            }

            transaksi.prosesTransaksi();
            System.out.print("Pilih Paket Bundling? (Y/T): ");
            String pilihan = input.nextLine();

            double total = 0;
            String item = "";

            if (pilihan.equalsIgnoreCase("Y")) {
                System.out.println(
                    "1. Hemat Sehat (Aqua + Roti) - Rp 8.000"
                );
                System.out.print("Pilih Paket: ");
                int paket = input.nextInt();
                input.nextLine();
                if (paket == 1) {
                    total = 8000;
                    item = "Aqua 600ml + Roti";
                } else {
                    System.out.println("Paket tidak tersedia!");
                    return;
                }
            } else {
                System.out.println("Daftar Barang:");
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(
                    "SELECT * FROM barang"
                );
                while (rs.next()) {
                    System.out.println(
                        rs.getString("id_barang") + " - " +
                        rs.getString("nama_barang") + " - Rp " +
                        rs.getDouble("harga")
                    );
                }

                System.out.print("Masukkan ID Barang: ");
                String idBarang = input.nextLine();
                System.out.print("Jumlah: ");
                int jumlah = input.nextInt();
                input.nextLine();

                PreparedStatement cek = conn.prepareStatement(
                    "SELECT * FROM barang WHERE id_barang = ?"
                );

                cek.setString(1, idBarang);
                ResultSet data = cek.executeQuery();

                if (!data.next()) {
                    System.out.println("Barang tidak ditemukan!");
                    return;
                }
                Barang b = new Barang(
                    data.getString("id_barang"),
                    data.getString("nama_barang"),
                    data.getDouble("harga"),
                    data.getInt("stok")
                );
                b.kurangiStok(jumlah);

                total = b.getHarga() * jumlah;
                item = b.getNamaBarang() + " x " + jumlah;
                PreparedStatement update = conn.prepareStatement(
                    "UPDATE barang SET stok = ? WHERE id_barang = ?"
                );

                update.setInt(1, b.getStok());
                update.setString(2, idBarang);
                update.executeUpdate();
            }

            double diskon = member ? total * 0.10 : 0;
            double bayar = total - diskon;

            System.out.println("\nTotal Belanja : Rp " + total);
            System.out.println("Diskon Member : Rp " + diskon);
            System.out.println("Total Bayar   : Rp " + bayar);

            System.out.print("Metode Bayar (Tunai/QRIS): ");
            String metode = input.nextLine();
            String kodeTransaksi = "TRS001";
            String sqlTransaksi =
                "INSERT INTO transaksi " +
                "(kode_transaksi, total, diskon, total_bayar, " +
                "metode_pembayaran, status_member) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

            PreparedStatement psTransaksi =
                conn.prepareStatement(
                    sqlTransaksi,
                    Statement.RETURN_GENERATED_KEYS
                );

            psTransaksi.setString(1, kodeTransaksi);
            psTransaksi.setDouble(2, total);
            psTransaksi.setDouble(3, diskon);
            psTransaksi.setDouble(4, bayar);
            psTransaksi.setString(5, metode);
            psTransaksi.setString(
                6, member ? "Member" : "Reguler"
            );

            psTransaksi.executeUpdate();
            ResultSet generated =
                psTransaksi.getGeneratedKeys();
            int idTransaksi = 0;
            if (generated.next()) {
                idTransaksi = generated.getInt(1);
            }

            System.out.println("\n=== STRUK TRANSAKSI ===");
            System.out.println("No. Transaksi : " + kodeTransaksi);
            SimpleDateFormat format =
                new SimpleDateFormat("dd-MM-yyyy HH:mm:ss");
            System.out.println(
                "Tanggal       : " + format.format(new Date())
            );

            System.out.println("Item          : " + item);
            System.out.println("Total         : Rp " + total);
            System.out.println("Diskon        : Rp " + diskon);
            System.out.println("Bayar         : Rp " + bayar);
            System.out.println("Metode Bayar  : " + metode);

            System.out.println("\nTransaksi berhasil!");

        } catch (Exception e) {
            System.out.println(
                "Terjadi kesalahan: " + e.getMessage()
            );
        }
    }
}
