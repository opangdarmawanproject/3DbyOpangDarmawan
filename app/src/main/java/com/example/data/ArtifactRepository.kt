package com.example.data

import com.example.engine3d.StoneFishMeshBuilder
import com.example.model.AnalysisCardData
import com.example.model.AnalysisMetric
import com.example.model.Hotspot3D
import com.example.model.WorkflowStage

object ArtifactRepository {

    val hotspots: List<Hotspot3D> = listOf(
        Hotspot3D(
            id = "eye_aperture",
            title = "Mata Berlubang Tembus",
            subtitle = "Negatif Ruang & Bevel Cekung",
            description = "Lubang mata dibor menembus seluruh ketebalan batu serpentin dari sisi depan hingga belakang. Tepian lubang dipahat melengkung cekung (concave bevel) sehingga menciptakan sorotan cahaya khas di bagian alis atas saat diputar dalam 3D.",
            worldX = StoneFishMeshBuilder.EYE_X,
            worldY = StoneFishMeshBuilder.EYE_Y,
            worldZ = 0.145f,
            focusYawDeg = 28f,
            focusPitchDeg = 8f,
            focusDistance = 1.38f,
            focusTargetX = StoneFishMeshBuilder.EYE_X - 0.02f,
            focusTargetY = StoneFishMeshBuilder.EYE_Y,
            badgeCode = "01"
        ),
        Hotspot3D(
            id = "skeleton_engraving",
            title = "Ukiran Kerangka X-Ray",
            subtitle = "Tulang Belakang Ganda & 14 Rusuk",
            description = "Dua garis sejajar melengkung membentuk tulang belakang, disertai ±14 guratan rusuk vertikal yang menjalar ke puncak sirip punggung dan perut. Goresan dangkal berwarna putih kapur ini merupakan ciri ikonik tradisi ukir batu X-Ray Arktik/Inuit.",
            worldX = StoneFishMeshBuilder.uToX(0.39f),
            worldY = StoneFishMeshBuilder.vToY(0.42f),
            worldZ = 0.155f,
            focusYawDeg = -10f,
            focusPitchDeg = 6f,
            focusDistance = 1.65f,
            focusTargetX = StoneFishMeshBuilder.uToX(0.39f),
            focusTargetY = StoneFishMeshBuilder.vToY(0.42f),
            badgeCode = "02"
        ),
        Hotspot3D(
            id = "dorsal_patina",
            title = "Patina Korteks & Moncong",
            subtitle = "Transisi Mineral Alami Dua Zona",
            description = "Area lereng punggung atas hingga ujung moncong mempertahankan kulit luar batu alami (cortex) berwarna cokelat-kelabu hangat bertekstur lebih kasar, kontras dengan tubuh utama abu-kebiruan yang dipoles satin. Terdapat garis mulut horizontal dengan takik ujung vertikal.",
            worldX = StoneFishMeshBuilder.uToX(0.82f),
            worldY = StoneFishMeshBuilder.vToY(0.49f),
            worldZ = 0.105f,
            focusYawDeg = 42f,
            focusPitchDeg = 14f,
            focusDistance = 1.55f,
            focusTargetX = StoneFishMeshBuilder.uToX(0.76f),
            focusTargetY = StoneFishMeshBuilder.vToY(0.48f),
            badgeCode = "03"
        ),
        Hotspot3D(
            id = "caudal_fan",
            title = "Ekor Kipas & Takik Punggung",
            subtitle = "8 Guratan Sirip & Siluet Asimetris",
            description = "Ekor berbentuk kipas melengkung asimetris dengan 8 garis pahatan sinar sirip putih. Di antara ekor dan puncak sirip dorsal terdapat lekukan U dalam (caudal peduncle) serta satu tonjolan bertingkat yang memberi ritme organik pada siluet 3D.",
            worldX = StoneFishMeshBuilder.uToX(0.11f),
            worldY = StoneFishMeshBuilder.vToY(0.46f),
            worldZ = 0.088f,
            focusYawDeg = -34f,
            focusPitchDeg = 10f,
            focusDistance = 1.65f,
            focusTargetX = StoneFishMeshBuilder.uToX(0.16f),
            focusTargetY = StoneFishMeshBuilder.vToY(0.44f),
            badgeCode = "04"
        ),
        Hotspot3D(
            id = "steel_pin",
            title = "Pin Baja Pusat Gravitasi",
            subtitle = "Penyangga Silinder Brushed Steel",
            description = "Batang pin logam vertikal berdiameter ramping tertanam tepat pada koordinat horizontal 45,4% — titik pusat massa ideal tepat di bawah puncak sirip dorsal dan urat mineral putih, memungkinkan patung tampak melayang ringan di atas plinth.",
            worldX = StoneFishMeshBuilder.uToX(0.4535f),
            worldY = StoneFishMeshBuilder.vToY(0.765f),
            worldZ = 0.035f,
            focusYawDeg = -20f,
            focusPitchDeg = 6f,
            focusDistance = 1.45f,
            focusTargetX = StoneFishMeshBuilder.uToX(0.4535f),
            focusTargetY = StoneFishMeshBuilder.vToY(0.79f),
            badgeCode = "05"
        ),
        Hotspot3D(
            id = "stone_plinth",
            title = "Plinth Batu Belah & Urat Krem",
            subtitle = "Tumpuan Granit Kasar Bertekstur",
            description = "Blok tumpuan batu persegi dengan tepi belahan pahat kasar (rough-hewn), permukaan atas datar berwarna abu berdebu, serta pita urat mineral horizontal krem-oker yang menyilang bagian depan plinth sebagai penyeimbang visual komposisi.",
            worldX = StoneFishMeshBuilder.uToX(0.448f),
            worldY = StoneFishMeshBuilder.vToY(0.90f),
            worldZ = 0.225f,
            focusYawDeg = 22f,
            focusPitchDeg = 16f,
            focusDistance = 1.68f,
            focusTargetX = StoneFishMeshBuilder.uToX(0.448f),
            focusTargetY = StoneFishMeshBuilder.vToY(0.87f),
            badgeCode = "06"
        )
    )

    val analysisMetrics: List<AnalysisMetric> = listOf(
        AnalysisMetric("Rasio Siluet", "1.71 : 1", "Proporsi lebar total vs tinggi keseluruhan artefak"),
        AnalysisMetric("Pusat Lubang Mata", "61.9% X", "Lubang tembus elips dengan bevel cekung 360°"),
        AnalysisMetric("Titik Pusat Massa", "45.4% X", "Posisi pin baja tepat di bawah puncak dorsal"),
        AnalysisMetric("Zona Material", "4 PBR", "Serpentin satin, korteks matte, baja, plinth granit")
    )

    val analysisCards: List<AnalysisCardData> = listOf(
        AnalysisCardData(
            id = "identification",
            category = "IDENTIFIKASI ARTEFAK",
            title = "Patung Ikan Batu Tradisi Ukir X-Ray",
            summary = "Benda ini adalah karya seni pahat batu (stone carving) bergaya kontemporer-etnik yang terinspirasi dari tradisi pahatan batu Inuit / Arktik (soapstone & serpentine sculpture). Ciri utamanya adalah penggambaran kerangka dalam (X-ray motif) yang digores langsung pada permukaan batu polos serta penggunaan lubang mata tembus sebagai ruang negatif.",
            keyPoints = listOf(
                "Siluet profil samping menghadap kanan dengan puncak sirip punggung tinggi dan lekukan ekor dalam.",
                "Komposisi museum modern: tubuh ikan melayang di atas pin baja tipis yang tertancap pada plinth batu belah.",
                "Desain dua sisi (double-sided sculptural slab): dirancang untuk dilihat dari 360° termasuk tembus pandang pada lubang mata."
            )
        ),
        AnalysisCardData(
            id = "geology_material",
            category = "MATERIAL & GEOLOGI PERMUKAAN",
            title = "Batu Serpentin / Soapstone Dua Zona & Patina Alami",
            summary = "Analisis kromatik dan pantulan spekular menunjukkan penggunaan satu bongkahan batu padat dengan dua tingkat finishing kontras — permukaan poles halus di tengah tubuh dan kulit batu mentah di lereng atas kepala.",
            keyPoints = listOf(
                "Tubuh Utama (Roughness ~0.32): Abu-abu kebiruan dingin berbintik mineral gelap dengan kilap lilin lembut (satin polish), terlihat jelas pada pantulan putih di atas alis mata.",
                "Korteks Punggung & Moncong (Roughness ~0.64): Transisi organik menuju abu kecokelatan/taupe kasar yang mempertahankan tekstur kulit batu asli.",
                "Urat Mineral Alami: Garis inklusi mineral putih krem melengkung turun di perut bagian tengah tepat menuju titik pemasangan pin, serta pita mineral oker horizontal di bagian depan plinth."
            )
        ),
        AnalysisCardData(
            id = "carving_tooling",
            category = "TEKNIK PAHAT & ANATOMI UKIRAN",
            title = "Guratan Kerangka Putih, Lubang Bor & Alur Mulut",
            summary = "Detail visual diukir setelah tahap pemolesan menggunakan alat gores ujung keras (scribe/burin), lalu dipertegas dengan kontras debu batu putih atau isian kapur di dalam alur pahatan.",
            keyPoints = listOf(
                "Tulang Belakang Ganda: Dua garis sejajar melengkung halus dari belakang rongga mata menuju pangkal ekor.",
                "Sistem Rusuk & Sirip: ±14 garis rusuk vertikal-miring menjalar naik ke puncak dorsal dan turun ke perut, ditambah 8 garis lengkung kipas pada ekor.",
                "Mulut & Mata Tembus: Goresan mulut lurus di ujung moncong dengan garis henti vertikal pendek; lubang mata dibor tembus dengan dinding silinder bagian dalam berwarna batu pucat matte."
            )
        ),
        AnalysisCardData(
            id = "3d_reconstruction_challenge",
            category = "TANTANGAN REKONSTRUKSI 3D",
            title = "Mengapa Single-Photo AI Biasa Gagal pada Benda Ini",
            summary = "Dari satu foto samping, model AI 3D generatif standar kerap mengalami 3 kegagalan fatal: menutup lubang mata menjadi cekungan buntu, membengkokkan pin baja tipis, dan merusak garis ukiran tulang putih menjadi blur.",
            keyPoints = listOf(
                "Solusi Lubang Mata: Wajib memakai topologi lubang tembus sejati (manifold tunnel) atau operasi Boolean presisi di Blender, bukan sekadar alpha cutout.",
                "Solusi Ukiran Halus: Detail guratan tulang harus dipisahkan menjadi High-Res Diffuse + Bump/Normal Map (minimal 2K–4K) agar bereaksi terhadap cahaya samping (raking light).",
                "Solusi Tumpuan: Pin logam dan plinth batu dipisahkan material PBR-nya (Metallic 0.88 untuk baja, Roughness 0.84 untuk granit belah)."
            )
        )
    )

    val workflowStages: List<WorkflowStage> = listOf(
        WorkflowStage(
            stepNumber = 1,
            phaseTitle = "Analisa Multimodal & Spesifikasi Geometri",
            aiStack = listOf("ChatGPT (GPT-4o)", "Claude 3.7/4 Sonnet", "Gemini 2.5 Pro"),
            objective = "Mengekstrak deskripsi anatomi presisi, rasio dimensi, zona material PBR, dan daftar bagian kritis (lubang mata tembus, pin baja, plinth) sebelum menyentuh generator 3D.",
            technicalSteps = listOf(
                "Unggah foto referensi ke GPT-4o & Gemini secara paralel untuk memetakan siluet, jumlah rusuk, transisi patina punggung, dan material plinth.",
                "Gunakan Claude untuk mensintesis hasil kedua analisa menjadi lembar spesifikasi JSON/Blueprint 3D (rasio 1.71:1, ketebalan slab proporsional, titik lubang mata di 61.9% X).",
                "Validasi konsistensi sisi belakang (apakah ukiran simetris dua sisi) agar tahap multi-view tidak berhalusinasi."
            ),
            outputFormat = "Blueprint Geometri + Master Prompt Multi-View",
            promptTitle = "Prompt Analisa (ChatGPT / Claude / Gemini)",
            promptTemplate = """Analyze this carved stone fish sculpture for production 3D reconstruction. Output:
1. Exact silhouette proportions (width:height ratio ~1.71:1, dorsal crest peak, caudal notch, tail fan).
2. Through-hole geometry for the pierced circular eye with concave beveled rim.
3. Dual-zone PBR stone material map: satin polished blue-grey soapstone/serpentine body vs matte weathered taupe-grey dorsal/snout cortex, plus white mineral vein.
4. Incised chalk-white X-ray skeleton engravings (double spine, 14 ribs, 8 tail rays, mouth groove).
5. Brushed stainless steel pin mount and rough-hewn granite plinth with horizontal ochre mineral band.
Generate consistent orthographic turn-around prompts for Front, Back, Top, and 3/4 views."""
        ),
        WorkflowStage(
            stepNumber = 2,
            phaseTitle = "Sintesis Multi-View 4 Sisi Konsisten",
            aiStack = listOf("Flux.1 Pro + ControlNet", "Zero123++", "MV-Adapter"),
            objective = "Mengubah 1 foto profil menjadi 4–6 sudut pandang ortografis (Depan, Belakang, Atas, Kanan, Kiri, 3/4) dengan pencahayaan studio netral tanpa bayangan keras.",
            technicalSteps = listOf(
                "Bersihkan latar belakang menjadi putih/abu netral 100% dan pertahankan lubang mata benar-benar transparan (alpha = 0).",
                "Jalankan Zero123++ atau MV-Adapter untuk menghasilkan sudut 3/4 kanan, 3/4 kiri, tampak atas (memperlihatkan ketebalan batu melengkung), dan tampak belakang.",
                "Perbaiki ketajaman garis tulang putih dan urat mineral plinth memakai Flux Inpainting jika tampak belakang terlalu buram."
            ),
            outputFormat = "4–6 PNG Orthographic Turnaround (2048px)",
            promptTitle = "Prompt Multi-View (Flux / Midjourney / MV-Adapter)",
            promptTemplate = """Orthographic 4-view museum turnaround sheet (front profile, back profile, top-down dorsal view, 3/4 isometric view) of a hand-carved grey-blue soapstone fish sculpture mounted via a thin vertical brushed steel pin onto a rectangular rough-hewn grey stone plinth. Pierced circular through-hole eye with beveled rim, warm taupe weathered stone patina on upper dorsal ridge and snout, delicate incised chalk-white fish skeleton spine, ribs, and tail fin rays on both sides, subtle horizontal beige mineral band on the stone base. Even neutral archival museum lighting, pure flat studio background, no dramatic shadows, consistent geometry across all views."""
        ),
        WorkflowStage(
            stepNumber = 3,
            phaseTitle = "Rekonstruksi Mesh 3D Multi-View (AI Image-to-3D)",
            aiStack = listOf("Rodin Gen-1.5", "Tripo3D 2.5", "Hunyuan3D 2.0"),
            objective = "Menghasilkan base mesh 3D bervolume lengkap dengan tekstur PBR awal (Albedo, Roughness, Normal) dari set gambar multi-view.",
            technicalSteps = listOf(
                "Rodin Gen-1.5 (Hyper3D) direkomendasikan sebagai engine utama dalam mode Multi-View + Quad Topology + PBR Material karena paling akurat menjaga proporsi patung batu dan celah antar-komponen.",
                "Hunyuan3D 2.0 (open-source) sangat kuat untuk tekstur batu resolusi tinggi dan bisa dijalankan lokal/cloud tanpa batas.",
                "Ekspor hasil terbaik dalam format .GLB dan .OBJ (high-poly 100k–300k faces) sebagai bahan penyempurnaan di tahap berikutnya."
            ),
            outputFormat = "Base Mesh High-Poly (.GLB / .OBJ) + 2K PBR Maps",
            promptTitle = "Pengaturan Parameter Engine 3D",
            promptTemplate = """Engine: Hyper3D Rodin Gen-1.5 / Hunyuan3D 2.0
Mode: Multi-View Image-to-3D (Front + 3/4 + Top + Back)
Topology: Quad Dominant (High Detail)
Material: PBR Enabled (Albedo + Roughness + Metallic + Normal)
Geometry Constraint: Preserve hollow pierced eye tunnel, rigid vertical steel pin, flat-bottomed rectangular stone plinth.
Tip: Export raw mesh from this app (.OBJ button below) to use directly as a precise 3D silhouette cage!"""
        ),
        WorkflowStage(
            stepNumber = 4,
            phaseTitle = "Presisi Lubang Mata, Sculpting & Retopologi",
            aiStack = listOf("Blender 4.3", "ZBrush", "Claude Python Scripting"),
            objective = "Memperbaiki cacat AI: memastikan lubang mata benar-benar tembus sempurna, pin baja lurus presisi, plinth rata, dan ukiran tulang memiliki kedalaman normal map nyata.",
            technicalSteps = listOf(
                "Impor mesh .OBJ (atau hasil Rodin) ke Blender. Gunakan Boolean Difference silinder elips pada koordinat mata lalu tambahkan Bevel Modifier halus pada bibir lubang.",
                "Ganti pin penyangga hasil AI dengan silinder matematis murni agar lurus sempurna dan tidak bengkok.",
                "Gunakan skrip Python Blender buatan Claude untuk melakukan Decimate/Quad Remesh ke ~15.000–25.000 segitiga (ringan untuk HP/web) serta Bake Normal Map 4K dari ukiran tulang."
            ),
            outputFormat = "Clean Manifold Mesh (~20K tris) + UV Unwrapped",
            promptTitle = "Prompt Skrip Otomasi Blender (Claude)",
            promptTemplate = """Write a Blender 4.3 Python (bpy) script to clean up an imported carved stone fish mesh:
1. Cut a clean elliptical through-hole at the eye center using a Boolean Difference modifier and apply a 4-segment concave bevel to the rim.
2. Replace the mounting rod with a perfectly vertical 24-segment brushed-steel cylinder aligned to the center of gravity.
3. Flatten the bottom of the stone plinth to Z=0.
4. Auto-unwrap non-overlapping UVs, bake 2048px Normal/AO maps, and export as Draco-compressed GLB ready for web viewing."""
        ),
        WorkflowStage(
            stepNumber = 5,
            phaseTitle = "Texturing PBR Dual-Zone & Shader Patina",
            aiStack = listOf("Substance 3D Painter", "Blender Shader Nodes", "ChatGPT GLSL"),
            objective = "Membuat respon cahaya realistis seperti batu asli di galeri museum — bukan plastik mengkilap atau warna datar.",
            technicalSteps = listOf(
                "Buat 4 Material Slot / Mask PBR: (1) Tubuh Serpentin Satin (Roughness 0.30–0.38), (2) Korteks Punggung & Moncong (Roughness 0.62–0.72), (3) Dinding Dalam Mata & Ukiran Kapur (Roughness 0.78–0.85), (4) Pin Baja (Metallic 0.90, Roughness 0.22).",
                "Proyeksikan tekstur foto asli pada sisi depan & belakang lalu padukan (tri-planar blend) dengan noise mineral 3D pada tepian lengkung agar nol jahitan UV.",
                "Konversi kontras garis tulang putih menjadi Height/Bump Map negatif (tercekung ke dalam) sehingga cahaya samping menampilkan bayangan guratan."
            ),
            outputFormat = "4K PBR Texture Set (ORM Packed + Normal)",
            promptTitle = "Prompt Shader PBR / Substance Recipe (ChatGPT)",
            promptTemplate = """Create a PBR material specification for a carved Inuit-style soapstone fish sculpture:
- Base Body: Cool slate-blue mottled serpentine, BaseColor #5C6873 with fine dark mineral speckles, Roughness 0.32 (waxy satin sheen).
- Dorsal/Snout Cortex: Weathered warm taupe-grey stone rind #9E9388, Roughness 0.65, subtle micro-pitting normal.
- Incised Engravings: Recessed -0.6mm bump groove, chalky bone-white #EAE4D7, Roughness 0.82.
- Mount Pin: Anisotropic brushed stainless steel, Metallic 0.90, Roughness 0.24.
- Plinth: Split rough-hewn granite with horizontal warm ochre vein #C5B399, Roughness 0.85."""
        ),
        WorkflowStage(
            stepNumber = 6,
            phaseTitle = "Kompresi GLB & Publikasi Link 3D Instan",
            aiStack = listOf("glTF-Transform (Draco/KTX2)", "Google <model-viewer>", "Cloudflare Pages / Sketchfab"),
            objective = "Menghasilkan satu tautan web publik yang langsung bisa dibuka di HP maupun desktop — putar 360°, zoom, ganti pencahayaan, hingga mode Augmented Reality (AR).",
            technicalSteps = listOf(
                "Kompres file .GLB memakai `gltf-transform optimize model.glb out.glb --compress draco --texture-compress webp` agar ukuran turun dari ~25 MB menjadi < 2.5 MB.",
                "Deploy HTML tunggal berbasis `<model-viewer>` (Google) ke Cloudflare Pages, Vercel, atau unggah langsung ke Sketchfab — keduanya menghasilkan 1 link permanen instan.",
                "Aktifkan atribut `camera-controls`, `auto-rotate`, `ar`, dan `environment-image=\"neutral\"` agar benda langsung bisa dijelajahi 3D begitu link diklik — persis seperti viewport 3D aktif di aplikasi ini!"
            ),
            outputFormat = "1 Link Web 3D + AR Instan (< 2.5 MB GLB)",
            promptTitle = "Kode HTML Siap-Pakai Link 3D (<model-viewer>)",
            promptTemplate = """<script type="module" src="https://ajax.googleapis.com/ajax/libs/model-viewer/4.0.0/model-viewer.min.js"></script>
<model-viewer src="ikan_batu_ukir.glb" alt="Patung Ikan Batu Ukir 3D"
  camera-controls auto-rotate ar shadow-intensity="1.2"
  exposure="1.05" environment-image="neutral"
  tone-mapping="aces" style="width:100%;height:100vh;background:#0b0e12;">
</model-viewer>"""
        )
    )
}
