# Jadwal Bola (Android native)

Kotlin + Jetpack Compose. Data dari Cloudflare Worker `jadwal-bola-api`
(`https://bola.catatan.dpdns.org`), endpoint `GET /matches`.

## Fitur
- Strip tanggal (H-3 s/d H+10), waktu tampil sesuai zona waktu perangkat
- Dikelompokkan per liga, logo tim/liga, skor, status LIVE/FT/Ditunda
- Info channel TV siaran
- Filter liga + cari tim
- Auto-refresh 60 dtk kalau ada laga live
- Warna dinamis (Material You) + dark mode

## Build & sign
GitHub Actions (`.github/workflows/build.yml`) tiap push ke `main`:
1. `gradle assembleRelease` (unsigned)
2. download **AOSP testkey** (`testkey.pk8` + `testkey.x509.pem`) dari mirror AOSP
3. `zipalign` + `apksigner sign`, lalu `apksigner verify`
4. upload artifact + GitHub Release (`build-N`, atau tag `v*`)

> AOSP testkey itu kunci PUBLIK. Cocok untuk sideload/testing, bukan untuk Play Store.

## Ganti endpoint API
Set repo variable `API_BASE` (Settings → Secrets and variables → Actions → Variables),
atau build lokal: `API_BASE=https://... gradle assembleRelease`.
