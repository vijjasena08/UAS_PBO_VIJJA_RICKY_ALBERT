# Rumah Sejoli - Point of Sale (JavaFX + PostgreSQL)

Aplikasi kasir Rumah Sejoli untuk UAS Proyek GUI (Group 12).

## Isi folder
- `src/` - source code program (JavaFX)
- `database/setup_rumah_sejoli_pgadmin.sql` - membuat database dari awal (pgAdmin, Query Tool)
- `database/tambah_tabel_pembayaran.sql` - migrasi untuk database lama (tambah tabel pembayaran)
- `database/oop_backup_pgadmin_custom.backup` - hasil export database dari pgAdmin (format Custom, dibaca dengan pg_restore)

## Cara menjalankan
1. Buat database `OOP` di PostgreSQL.
2. Jalankan `database/setup_rumah_sejoli_pgadmin.sql` di Query Tool.
3. Isi password user `Ricky` di `src/main/java/database/PostgreSQLConnection.java` (ganti `ISI_PASSWORD_USER_RICKY`).
4. Jalankan `Main` dari VS Code.

## Akun login (contoh)
- kasir@rumahsejoli.com / Sejoli@2026
- ricky@rumahsejoli.com / Ricky@2026
