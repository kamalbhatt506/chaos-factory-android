package com.example.game.model

import androidx.compose.ui.graphics.Color

object GameCatalog {

    val worldPalettes: Map<WorldId, WorldPalette> = mapOf(
        WorldId.CRAZY_FACTORY to WorldPalette(
            skyTop = Color(0xFF42C4F5),
            skyBottom = Color(0xFFC8F3FF),
            bgHillFar = Color(0xFF6BC5D2),
            bgHillNear = Color(0xFF3E9EB0),
            pipeColor = Color(0xFFFF7A3D),
            pipeHighlight = Color(0xFFFFB284),
            platformTop = Color(0xFFFFC13B),
            platformBody = Color(0xFF4A5D7A),
            platformTrim = Color(0xFF283548),
            accentColor = Color(0xFFFF6B2B),
            gearColor = Color(0xFFF5B727),
            hazardGlow = Color(0xFFFF5252)
        ),
        WorldId.ELECTRIC_ZONE to WorldPalette(
            skyTop = Color(0xFF1F4287),
            skyBottom = Color(0xFF3F88C5),
            bgHillFar = Color(0xFF27529E),
            bgHillNear = Color(0xFF1B3A73),
            pipeColor = Color(0xFF00D2FF),
            pipeHighlight = Color(0xFF9BF0FF),
            platformTop = Color(0xFF36F1CD),
            platformBody = Color(0xFF243352),
            platformTrim = Color(0xFF131D33),
            accentColor = Color(0xFF00E5FF),
            gearColor = Color(0xFF56CCF2),
            hazardGlow = Color(0xFFFFEA00)
        ),
        WorldId.CANDY_MACHINE to WorldPalette(
            skyTop = Color(0xFFFF88C2),
            skyBottom = Color(0xFFFFE5F1),
            bgHillFar = Color(0xFFFFB5D8),
            bgHillNear = Color(0xFFF48FB1),
            pipeColor = Color(0xFF45E0C9),
            pipeHighlight = Color(0xFFAFF7EC),
            platformTop = Color(0xFFFF4D8D),
            platformBody = Color(0xFFFFD166),
            platformTrim = Color(0xFFD69A1F),
            accentColor = Color(0xFFFF4D8D),
            gearColor = Color(0xFFFF75A0),
            hazardGlow = Color(0xFFFF1744)
        ),
        WorldId.ROBOT_LAB to WorldPalette(
            skyTop = Color(0xFF2E3D59),
            skyBottom = Color(0xFF6B85A8),
            bgHillFar = Color(0xFF3A4E70),
            bgHillNear = Color(0xFF293852),
            pipeColor = Color(0xFF7CE652),
            pipeHighlight = Color(0xFFC4FFAD),
            platformTop = Color(0xFF9FFFCB),
            platformBody = Color(0xFF3C495E),
            platformTrim = Color(0xFF222A38),
            accentColor = Color(0xFF5BE34B),
            gearColor = Color(0xFFB5C7DD),
            hazardGlow = Color(0xFFFF2A5F)
        ),
        WorldId.FINAL_CHAOS to WorldPalette(
            skyTop = Color(0xFF5A1E47),
            skyBottom = Color(0xFFFF6B3D),
            bgHillFar = Color(0xFF7C2748),
            bgHillNear = Color(0xFF4B1A33),
            pipeColor = Color(0xFFFFB703),
            pipeHighlight = Color(0xFFFFE28A),
            platformTop = Color(0xFFFF595E),
            platformBody = Color(0xFF312238),
            platformTrim = Color(0xFF1A101F),
            accentColor = Color(0xFFFFC82E),
            gearColor = Color(0xFFFF8C42),
            hazardGlow = Color(0xFFFF1E56)
        )
    )

    val skins = listOf(
        SkinDef(
            id = "classic",
            name = "Classic Bobo",
            cost = 0,
            bodyColor = Color(0xFF23C4ED),
            bodyShade = Color(0xFF0A8EB5),
            gloveColor = Color(0xFFFF6B2B),
            accentColor = Color(0xFFFFD43B),
            tagline = "Original factory troublemaker"
        ),
        SkinDef(
            id = "mint",
            name = "Robo Mint",
            cost = 80,
            bodyColor = Color(0xFF2EE59D),
            bodyShade = Color(0xFF129C66),
            gloveColor = Color(0xFFFFE066),
            accentColor = Color(0xFF00C2D1),
            tagline = "Freshly debugged & extra bouncy"
        ),
        SkinDef(
            id = "candy",
            name = "Candy Pop",
            cost = 140,
            bodyColor = Color(0xFFFF65A3),
            bodyShade = Color(0xFFC72B6B),
            gloveColor = Color(0xFF5CF2E0),
            accentColor = Color(0xFFFFF07C),
            tagline = "98% frosting, 2% bolts"
        ),
        SkinDef(
            id = "lava",
            name = "Lava Punk",
            cost = 220,
            bodyColor = Color(0xFFFF5E3A),
            bodyShade = Color(0xFFBA2810),
            gloveColor = Color(0xFF2D3142),
            accentColor = Color(0xFFFFEA00),
            tagline = "Too hot to convey"
        ),
        SkinDef(
            id = "golden",
            name = "Golden Bot",
            cost = 320,
            bodyColor = Color(0xFFFFD43B),
            bodyShade = Color(0xFFD49100),
            gloveColor = Color(0xFFFF4D8D),
            accentColor = Color(0xFFFFFFFF),
            tagline = "Pure shiny bragging rights"
        ),
        SkinDef(
            id = "cosmic",
            name = "Cosmic Star",
            cost = 450,
            bodyColor = Color(0xFF7B5CFA),
            bodyShade = Color(0xFF472BB0),
            gloveColor = Color(0xFF39F0FF),
            accentColor = Color(0xFFFFD166),
            tagline = "Powered by stardust gears"
        )
    )

    val accessories = listOf(
        AccessoryDef("none", "Antenna Bobble", 0, "●", "Classic glowing wiggly orb"),
        AccessoryDef("hardhat", "Safety Hat", 60, "⛑", "OSHA would still say no"),
        AccessoryDef("propeller", "Propeller Cap", 110, "✦", "Extra goofy spin energy"),
        AccessoryDef("shades", "Cool Shades", 150, "⌐", "For stylish factory escapes"),
        AccessoryDef("cape", "Hero Cape", 210, "⚑", "Flutters dramatically in mid-air"),
        AccessoryDef("crown", "Chaos Crown", 350, "♛", "Official boss of Bobo-land")
    )

    val achievements = listOf(
        AchievementDef("first_escape", "First Escape", "Complete your very first level", 40, "★"),
        AchievementDef("coin_50", "Pocket Jingle", "Collect 50 coins total", 50, "◉"),
        AchievementDef("coin_250", "Coin Hoarder", "Collect 250 coins total", 120, "◎"),
        AchievementDef("secret_finder", "Sneaky Bobo", "Discover a hidden secret room", 60, "?"),
        AchievementDef("double_jump", "Air Acrobats", "Use double jump 15 times", 35, "↑"),
        AchievementDef("bot_stomper", "Bonk Master", "Stomp 5 patrol robots", 75, "⚔"),
        AchievementDef("shield_save", "Saved by Bubble", "Block a hit with a Shield", 55, "⛨"),
        AchievementDef("world1_clear", "Factory Graduate", "Beat all 10 levels in Crazy Factory", 150, "⚙"),
        AchievementDef("world3_clear", "Sugar Rush", "Beat a level in Candy Machine", 100, "♥"),
        AchievementDef("daily_hero", "Daily Daredevil", "Complete a Daily Challenge", 120, "☀"),
        AchievementDef("endless_100", "Chaos Runner", "Reach 100m in Endless Chaos", 100, "∞"),
        AchievementDef("boss_win", "Escape Master", "Defeat Dr. Clank-Bot 9000!", 300, "♛")
    )

    val funnyAnnouncements = listOf(
        "Reminder: Do NOT push the big red button!",
        "Notice: Floor is slightly ticklish today.",
        "Conveyor speed adjusted by Bobo's sneeze.",
        "Warning: Crates may fall when yelled at.",
        "Employee of the Month: Still not Bobo.",
        "Candy vat pressure at 104% yumminess!",
        "Fun fact: Gears are terrible pillows.",
        "Breaking: Bobo voided the factory warranty!",
        "Robot Lab reminds you: Robots love stomps?",
        "Caution: Gravity feeling extra spicy today!"
    )

    val chaosEvents = listOf(
        "🔄 CONVEYORS REVERSED!",
        "📦 EXPRESS CRATE DROP!",
        "⚡ OVERCLOCKED GEARS!",
        "🎈 BOUNCY SHOES TIME!",
        "✨ FREE BONUS COINS!"
    )

    fun skinById(id: String): SkinDef = skins.find { it.id == id } ?: skins.first()
    fun accessoryById(id: String): AccessoryDef = accessories.find { it.id == id } ?: accessories.first()
}
