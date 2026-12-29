package com.fameboyq.aetherassist.client.ai;

import java.util.Locale;

/**
 * Built-in instant offline Minecraft assistant knowledge base.
 * Answers common gameplay questions immediately out of the box even before the player configures an API key or Ollama.
 */
public final class OfflineKnowledgeBase {
    private OfflineKnowledgeBase() {}

    public record PlayerContext(
            String heldItem,
            String offhandItem,
            String dimension,
            String biome,
            int x,
            int y,
            int z,
            int health,
            int maxHealth,
            int food,
            String targetName
    ) {
        public String toPromptSummary() {
            return String.format(
                    "Player context -> Dimension: %s, Biome: %s, Coords: (%d, Y=%d, %d), Health: %d/%d, Food: %d/20, Held: %s, Offhand: %s, Looking at: %s",
                    dimension, biome, x, y, z, health, maxHealth, food, heldItem, offhandItem, targetName
            );
        }
    }

    public static String answer(String rawQuestion, PlayerContext ctx, boolean ru) {
        String q = rawQuestion.toLowerCase(Locale.ROOT);

        // Held item / looking at inspection
        if (containsAny(q, "руке", "держу", "смотрю", "in my hand", "holding", "looking at", "what is this", "что это")) {
            if (ctx != null) {
                if (ru) {
                    return "В руке у тебя: " + ctx.heldItem() + ". Ты смотришь на: " + ctx.targetName()
                            + ". Локация: " + ctx.biome() + " (" + ctx.dimension() + ", Y=" + ctx.y() + "). "
                            + hintOnline(true);
                }
                return "You're holding: " + ctx.heldItem() + ". Looking at: " + ctx.targetName()
                        + ". Location: " + ctx.biome() + " (" + ctx.dimension() + ", Y=" + ctx.y() + "). "
                        + hintOnline(false);
            }
        }

        // Diamonds & Ores
        if (containsAny(q, "алмаз", "diamond", "руда", "руд", "ore", "незерит", "netherite", "обломк", "debris", "желез", "iron", "золот", "gold")) {
            String yNote = (ctx != null)
                    ? (ru ? " Сейчас ты на Y=" + ctx.y() + "." : " You are currently at Y=" + ctx.y() + ".")
                    : "";
            if (ru) {
                return "Лучшие высоты для руд в Minecraft: Алмазы -> Y=-58 (максимум у бедрока, копай тоннели 1x2 на -58); "
                        + "Древние обломки (Незерит) -> Ад Y=15 (кроватями или TNT); "
                        + "Железо -> Y=16 или горы Y=232; Золото -> Y=-16 (в Бесплодных землях до Y=256); "
                        + "Уголь -> Y=95; Лазурит -> Y=0; Редстоун -> Y=-58." + yNote;
            }
            return "Best ore Y-levels: Diamonds -> Y=-58 (strip-mine at -58 to avoid lava lakes); "
                    + "Ancient Debris (Netherite) -> Nether Y=15 (beds or TNT); "
                    + "Iron -> Y=16 or stony peaks Y=232; Gold -> Y=-16 (Badlands up to Y=256); "
                    + "Coal -> Y=95; Lapis -> Y=0; Redstone -> Y=-58." + yNote;
        }

        // Enchanting & Mending
        if (containsAny(q, "зачар", "чар", "enchant", "починк", "mending", "книжн", "bookshelf", "уровень 30")) {
            if (ru) {
                return "Для чар 30 уровня поставь 15 книжных полок вокруг стола зачарования на расстоянии 1 блока (без ковров и факелов между ними). "
                        + "Починку (Mending) нельзя получить на столе — её продаёт житель-библиотекарь (ломай и ставь кафедру, пока не выпадет книга, цена от 10 изумрудов) или находят в сундуках и на рыбалке.";
            }
            return "For level 30 enchants, place 15 bookshelves 1 block away from the Enchanting Table with air in between (no torches or carpets). "
                    + "Mending cannot appear on the table — get it by cycling a Librarian villager's lectern trade (starts at 10 emeralds), fishing, or structure chests.";
        }

        // Potions & Brewing
        if (containsAny(q, "зель", "варить", "potion", "brew", "огнестойк", "fire res", "силы", "strength", "ночн", "night vision")) {
            if (ru) {
                return "База зельеварения: 1) Пузырьки воды + Нарост Незера = Неловкое зелье (Awkward Potion). "
                        + "2) Главный ингредиент: Огненный порошок -> Сила, Сгусток магмы -> Огнестойкость, Золотая морковь -> Ночное зрение, Сахар -> Скорость, Сверкающий ломтик арбуза -> Лечение. "
                        + "3) Модификаторы: Редстоун (увеличивает время), Светопыль (усиливает уровень II), Порох (взрывное).";
            }
            return "Brewing basics: 1) Water Bottles + Nether Wart = Awkward Potion. "
                    + "2) Add effect: Blaze Powder (Strength), Magma Cream (Fire Resistance), Golden Carrot (Night Vision), Sugar (Swiftness), Glistering Melon (Healing). "
                    + "3) Modifiers: Redstone (longer duration), Glowstone Dust (Level II), Gunpowder (Splash).";
        }

        // Beacon & Wither
        if (containsAny(q, "маяк", "beacon", "визер", "иссушител", "wither")) {
            if (ru) {
                return "Маяк крафтится из 5 стекла, 3 обсидиана и 1 Звезды Незера (падает с Визера: 4 песка/почвы душ в форме T + 3 черепа визер-скелета). "
                        + "Полная пирамида 4 уровня (Спешка II / Haste II) требует 164 блока (железа, золота, изумрудов, алмазов или незерита): слои 9x9, 7x7, 5x5, 3x3.";
            }
            return "A Beacon requires 5 Glass, 3 Obsidian, and 1 Nether Star (from defeating the Wither: 4 Soul Sand/Soil in a T-shape + 3 Wither Skeleton Skulls). "
                    + "A full Level 4 pyramid (unlocks Haste II) takes 164 mineral blocks: 9x9, 7x7, 5x5, and 3x3 layers.";
        }

        // End / Dragon / Elytra
        if (containsAny(q, "энд", "дракон", "элитр", "крыль", "dragon", "elytra", "end city", "шалкер", "shulker")) {
            if (ru) {
                return "Чтобы найти крепость Энда, кидай Око Эндера (Огненный порошок + Жемчуг Эндера). "
                        + "На драконе сперва сломай кристаллы на башнях (2 из них в решётках), бери ведро воды и тыкву/кровати. "
                        + "После победы прыгни в маленький портал на краю острова и ищи Город Энда с кораблём — внутри рамка с Элитрами и головой дракона.";
            }
            return "Throw Eyes of Ender (Blaze Powder + Ender Pearl) to locate a Stronghold. "
                    + "In the End fight, destroy all End Crystals first (2 are caged), keep a water bucket for Endermen/fall saves, and damage the Dragon when it perches. "
                    + "Afterward, enter the End Gateway to find an End City ship containing the Elytra.";
        }

        // Trial Chambers & Mace
        if (containsAny(q, "булав", "mace", "дворец испыт", "trial chamber", "бриз", "breeze", "тяжёлое ядро", "heavy core")) {
            if (ru) {
                return "Булава (Mace) крафтится из Стержня вихря (Breeze Rod) и Тяжёлого ядра (Heavy Core). "
                        + "Тяжёлое ядро выпадает (~7.5%) из Зловещего хранилища (Ominous Vault) во Дворце испытаний (Trial Chambers) — купи карту у картографа, выпей Зловещую бутыль и выбей Зловещий ключ с испытаний.";
            }
            return "Craft the Mace with 1 Breeze Rod + 1 Heavy Core. "
                    + "Heavy Cores drop (~7.5%) from Ominous Vaults inside Trial Chambers (buy a Trial Explorer Map from a Cartographer villager and trigger Ominous Trials with an Ominous Bottle).";
        }

        // Coordinates / Biome check
        if (containsAny(q, "где я", "координат", "биом", "where am i", "coords", "biome")) {
            if (ctx != null) {
                if (ru) {
                    return String.format("Твои координаты: X=%d, Y=%d, Z=%d | Биом: %s | Измерение: %s | HP: %d/%d.",
                            ctx.x(), ctx.y(), ctx.z(), ctx.biome(), ctx.dimension(), ctx.health(), ctx.maxHealth());
                }
                return String.format("Coords: X=%d, Y=%d, Z=%d | Biome: %s | Dimension: %s | HP: %d/%d.",
                        ctx.x(), ctx.y(), ctx.z(), ctx.biome(), ctx.dimension(), ctx.health(), ctx.maxHealth());
            }
        }

        // Default offline help
        if (ru) {
            return "Сейчас активен быстрый офлайн-режим (ключ API не указан). Я уже знаю про руды/алмазы, чары/починку, зелья, маяк/Визера, Энд/Элитры, Булаву и предмет в твоей руке! "
                    + hintOnline(true);
        }
        return "Running in instant offline mode (no API key set yet). Ask me about ore Y-levels, enchanting/Mending, brewing, Beacons, the End/Elytra, Trial Chambers/Mace, or what's in your hand! "
                + hintOnline(false);
    }

    private static String hintOnline(boolean ru) {
        return ru
                ? "Для полных ответов как в ChatGPT нажми K -> Настройки и подключи бесплатный Groq, Gemini или локальную Ollama."
                : "For full ChatGPT-level answers on any topic, press K -> Settings and connect free Groq, Gemini, or local Ollama.";
    }

    private static boolean containsAny(String text, String... keys) {
        for (String k : keys) {
            if (text.contains(k)) return true;
        }
        return false;
    }
}
