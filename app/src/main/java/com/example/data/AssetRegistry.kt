package com.example.data

/**
 * Explicit 3D asset registry for seamless future GLB/GLTF model upgrades.
 *
 * Current runtime uses articulated procedural OpenGL ES meshes faithful to the
 * official Sheru Bhai character specification (ivory-white lion face, massive
 * flowing layered white/silver mane, pure-white 3-piece tailored suit, 3 layered
 * gold chains, gold wristwatch, white leather shoes, black aviator sunglasses).
 * Replace any entry's glbPath once external licensed models are bundled in assets/.
 */
object AssetRegistry {
    data class AssetEntry(
        val id: String,
        val displayName: String,
        val category: String,
        val activeBackend: String,
        val targetGlbPath: String,
    )

    val entries: List<AssetEntry> = listOf(
        AssetEntry(
            id = "sheru_bhai_default",
            displayName = "Sheru Bhai – White Lion Don",
            category = "Hero Character",
            activeBackend = "Procedural Articulated 3D (Layered Mane + 3-Piece Suit)",
            targetGlbPath = "assets/models/characters/sheru_bhai_white_lion.glb",
        ),
        AssetEntry(
            id = "villain_black_panther",
            displayName = "Black Panther",
            category = "Boss Character",
            activeBackend = "Procedural Articulated 3D",
            targetGlbPath = "assets/models/characters/black_panther.glb",
        ),
        AssetEntry(
            id = "villain_black_tiger",
            displayName = "Black Tiger",
            category = "Boss Character",
            activeBackend = "Procedural Articulated 3D",
            targetGlbPath = "assets/models/characters/black_tiger.glb",
        ),
        AssetEntry(
            id = "villain_chhote_boss",
            displayName = "Chhote Boss",
            category = "Boss Character",
            activeBackend = "Procedural Articulated 3D",
            targetGlbPath = "assets/models/characters/chhote_boss.glb",
        ),
        AssetEntry(
            id = "royal_sedan",
            displayName = "Royal Black Sedan",
            category = "Luxury Vehicle",
            activeBackend = "Procedural 3D Chassis + Rotating Wheels",
            targetGlbPath = "assets/models/vehicles/royal_sedan.glb",
        ),
        AssetEntry(
            id = "royal_suv",
            displayName = "Royal Black SUV (Thar-Style)",
            category = "Luxury Vehicle",
            activeBackend = "Procedural 3D Boxy Chassis + Rear Spare Tire",
            targetGlbPath = "assets/models/vehicles/royal_suv.glb",
        ),
        AssetEntry(
            id = "royal_superbike",
            displayName = "Royal Cruiser Bike",
            category = "Superbike",
            activeBackend = "Procedural 3D 2-Wheel Frame + Forks + Exhaust",
            targetGlbPath = "assets/models/vehicles/royal_superbike.glb",
        ),
        AssetEntry(
            id = "golden_beast",
            displayName = "Golden Beast Supercar",
            category = "Luxury Vehicle",
            activeBackend = "Procedural 3D Aero Chassis + Spoiler",
            targetGlbPath = "assets/models/vehicles/golden_beast.glb",
        ),
        AssetEntry(
            id = "armored_boss_suv",
            displayName = "Armored Royal Boss SUV",
            category = "Luxury Vehicle",
            activeBackend = "Procedural 3D Heavy Armored Body",
            targetGlbPath = "assets/models/vehicles/armored_boss_suv.glb",
        ),
    )
}
