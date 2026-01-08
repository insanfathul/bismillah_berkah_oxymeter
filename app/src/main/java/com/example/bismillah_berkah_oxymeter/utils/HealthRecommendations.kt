package com.example.bismillah_berkah_oxymeter.utils

import com.example.bismillah_berkah_oxymeter.data.HealthClassification

/**
 * Kelas untuk menghasilkan rekomendasi kesehatan berdasarkan data vital
 *
 * Referensi medis yang digunakan:
 * 1. American Heart Association (AHA) - Heart Rate Guidelines
 * 2. World Health Organization (WHO) - Oxygen Saturation Standards
 * 3. Mayo Clinic - Vital Signs Reference
 * 4. Cleveland Clinic - Heart Health Guidelines
 * 5. NHS (UK) - Pulse Oximetry Guidelines
 */
object HealthRecommendations {

    /**
     * Mendapatkan rekomendasi berdasarkan detak jantung
     *
     * Standar AHA:
     * - Normal dewasa istirahat: 60-100 bpm
     * - Atlet terlatih bisa 40-60 bpm (normal)
     * - Bradykardia: <60 bpm
     * - Takikardia: >100 bpm
     */
    fun getHeartRateRecommendations(bpm: Int): List<String> {
        return when {
            bpm < 50 -> listOf(
                "⚠️ PERINGATAN: Detak jantung sangat rendah (Bradykardia berat)",
                "🏥 Segera konsultasi ke dokter atau kunjungi IGD",
                "💊 Jika mengonsumsi obat beta-blocker, informasikan ke dokter",
                "🛋️ Berbaring dengan kaki sedikit terangkat",
                "☕ Hindari minuman berkafein berlebihan",
                "📞 Hubungi 118/119 jika disertai pusing atau pingsan"
            )
            bpm in 50..59 -> listOf(
                "ℹ️ Detak jantung sedikit di bawah normal",
                "🏃 Normal untuk atlet atau orang yang aktif berolahraga",
                "💤 Bisa terjadi saat tidur atau sangat rileks",
                "🩺 Konsultasi dokter jika sering merasa lelah atau pusing",
                "📝 Catat aktivitas dan gejala untuk konsultasi dokter"
            )
            bpm in 60..100 -> listOf(
                "✅ Detak jantung dalam rentang normal",
                "💪 Pertahankan gaya hidup sehat",
                "🚶 Lanjutkan aktivitas fisik teratur (150 menit/minggu)",
                "🥗 Konsumsi makanan sehat untuk jantung",
                "😴 Pastikan tidur cukup 7-9 jam per malam"
            )
            bpm in 101..120 -> listOf(
                "⚡ Detak jantung sedikit tinggi (Takikardia ringan)",
                "🧘 Praktikkan teknik relaksasi dan pernapasan dalam",
                "☕ Kurangi konsumsi kafein dan alkohol",
                "💧 Pastikan hidrasi yang cukup",
                "😰 Kelola stres dengan meditasi atau yoga",
                "🌡️ Periksa apakah ada demam atau infeksi"
            )
            else -> listOf(
                "🚨 BAHAYA: Detak jantung sangat tinggi!",
                "🏥 Segera cari pertolongan medis",
                "🛋️ Duduk atau berbaring di tempat yang aman",
                "🌬️ Lakukan pernapasan dalam dan pelan",
                "❄️ Kompres dingin di dahi jika tersedia",
                "📞 Hubungi 118/119 jika disertai nyeri dada",
                "⛔ Jangan melakukan aktivitas berat"
            )
        }
    }

    /**
     * Mendapatkan rekomendasi berdasarkan saturasi oksigen
     *
     * Standar WHO:
     * - Normal: ≥95%
     * - Hipoksemia ringan: 90-94%
     * - Hipoksemia sedang: 85-89%
     * - Hipoksemia berat: <85%
     */
    fun getSpO2Recommendations(spo2: Int): List<String> {
        return when {
            spo2 >= 95 -> listOf(
                "✅ Saturasi oksigen normal dan sehat",
                "🌳 Udara yang Anda hirup tercukupi dengan baik",
                "🏃 Aman untuk beraktivitas fisik normal",
                "🌿 Pertahankan lingkungan dengan ventilasi baik"
            )
            spo2 in 90..94 -> listOf(
                "⚠️ Saturasi oksigen sedikit di bawah normal",
                "🌬️ Latih pernapasan dalam: tarik napas 4 detik, tahan 4 detik, buang 4 detik",
                "🪟 Buka jendela untuk sirkulasi udara segar",
                "🧍 Coba posisi tegak atau duduk",
                "🩺 Konsultasi dokter jika berlangsung terus",
                "😷 Jika baru sembuh dari COVID/flu, pantau terus"
            )
            spo2 in 85..89 -> listOf(
                "🚨 PERINGATAN: Saturasi oksigen rendah!",
                "🏥 Segera cari pertolongan medis",
                "🛏️ Coba posisi prone (tengkurap) jika memungkinkan",
                "🌬️ Bernapas dalam dan teratur",
                "⛔ Hindari aktivitas fisik",
                "📞 Hubungi dokter atau IGD terdekat"
            )
            else -> listOf(
                "🚨 KRITIS: Saturasi oksigen sangat rendah!",
                "🚑 SEGERA HUBUNGI 118/119 ATAU KE IGD!",
                "💨 Gunakan oksigen tambahan jika tersedia",
                "🛏️ Berbaring dengan kepala sedikit terangkat",
                "⛔ JANGAN tinggalkan pasien sendirian",
                "📋 Siapkan riwayat kesehatan untuk tim medis"
            )
        }
    }

    /**
     * Mendapatkan rekomendasi umum berdasarkan klasifikasi keseluruhan
     */
    fun getGeneralRecommendations(classification: HealthClassification): List<String> {
        return when (classification) {
            HealthClassification.NORMAL -> listOf(
                "🎉 Status kesehatan Anda baik!",
                "📊 Terus pantau secara berkala",
                "🥗 Jaga pola makan seimbang",
                "💧 Minum air 8 gelas per hari",
                "🚶 Olahraga teratur 30 menit/hari",
                "😴 Tidur cukup 7-9 jam"
            )
            HealthClassification.WARNING -> listOf(
                "⚠️ Perlu perhatian terhadap kondisi kesehatan",
                "📝 Catat semua gejala yang dirasakan",
                "🩺 Jadwalkan konsultasi dengan dokter",
                "🧘 Praktikkan teknik relaksasi",
                "📊 Pantau lebih sering (setiap 1-2 jam)",
                "⛔ Hindari aktivitas berat sementara"
            )
            HealthClassification.DANGER -> listOf(
                "🚨 KONDISI MEMERLUKAN PERHATIAN MEDIS SEGERA!",
                "🏥 Segera ke fasilitas kesehatan terdekat",
                "📞 Hubungi 118/119 jika darurat",
                "👥 Jangan sendirian, minta bantuan orang terdekat",
                "📋 Siapkan informasi riwayat kesehatan",
                "⛔ JANGAN mengemudi sendiri ke rumah sakit"
            )
            HealthClassification.UNKNOWN -> listOf(
                "❓ Data tidak tersedia",
                "🔄 Pastikan sensor terpasang dengan benar",
                "👆 Letakkan jari dengan stabil di sensor",
                "🔋 Periksa baterai perangkat"
            )
        }
    }

    /**
     * Mendapatkan semua rekomendasi berdasarkan BPM dan SpO2
     */
    fun getAllRecommendations(bpm: Int, spo2: Int, classification: HealthClassification): List<String> {
        val recommendations = mutableListOf<String>()

        // Header berdasarkan klasifikasi
        recommendations.add(
            when (classification) {
                HealthClassification.NORMAL -> "📊 HASIL ANALISIS: STATUS NORMAL"
                HealthClassification.WARNING -> "⚠️ HASIL ANALISIS: PERLU PERHATIAN"
                HealthClassification.DANGER -> "🚨 HASIL ANALISIS: MEMERLUKAN TINDAKAN SEGERA"
                HealthClassification.UNKNOWN -> "❓ HASIL ANALISIS: DATA TIDAK VALID"
            }
        )

        recommendations.add("─".repeat(40))

        // Rekomendasi heart rate
        recommendations.add("💓 Detak Jantung: $bpm BPM")
        recommendations.addAll(getHeartRateRecommendations(bpm))

        recommendations.add("")

        // Rekomendasi SpO2
        recommendations.add("🫁 Saturasi Oksigen: $spo2%")
        recommendations.addAll(getSpO2Recommendations(spo2))

        recommendations.add("")
        recommendations.add("─".repeat(40))

        // Rekomendasi umum
        recommendations.add("📋 Saran Umum:")
        recommendations.addAll(getGeneralRecommendations(classification))

        return recommendations
    }

    /**
     * Mendapatkan status text untuk heart rate
     */
    fun getHeartRateStatus(bpm: Int): String {
        return when {
            bpm < 50 -> "Bradykardia Berat"
            bpm in 50..59 -> "Bradykardia Ringan"
            bpm in 60..100 -> "Normal"
            bpm in 101..120 -> "Takikardia Ringan"
            else -> "Takikardia Berat"
        }
    }

    /**
     * Mendapatkan status text untuk SpO2
     */
    fun getSpO2Status(spo2: Int): String {
        return when {
            spo2 >= 95 -> "Normal"
            spo2 in 90..94 -> "Hipoksemia Ringan"
            spo2 in 85..89 -> "Hipoksemia Sedang"
            else -> "Hipoksemia Berat"
        }
    }
}